package picus.reporting.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import picus.catalog.api.CatalogQueryService;
import picus.identity.api.UserRole;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReport.MeasureCategoryKey;
import picus.reporting.domain.SectionOneReportRepository;

/**
 * Salvataggi concorrenti della Sezione 1 visti dall'OPT (#213). Un'altra transazione cambia la consegna mentre la
 * richiesta è in corso, quindi il conflitto emerge davvero al commit; il servizio rilegge e decide, il controller
 * mostra solo l'esito. Senza {@code @Transactional}: ogni richiesta ha la sua transazione, come in produzione.
 */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:reporting-s1-conflicts",
        "picus.reporting.submission-grace-days=400"})
@AutoConfigureMockMvc
class SectionOneConflictFlowTests {

    private static final UUID OPT_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OTHER_TAB_ACCOUNT = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000213");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CatalogQueryService catalog;

    @Autowired
    private SectionOneReportRepository repository;

    @Autowired
    private ConcurrentWriter otherTab;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    private final ReportingQuarter quarter = ReportingQuarter.current().previous();
    private UUID measureId;

    @BeforeEach
    void measure() {
        measureId = catalog.activeMeasures().get(0).id();
    }

    @AfterEach
    void clean() {
        otherTab.change = null;
        jdbc.update("delete from section_one_entries");
        jdbc.update("delete from section_one_reports");
    }

    /** Prima del prossimo salvataggio, un'altra scheda del browser cambia la consegna e salva. */
    private void otherTabWritesFirst(Consumer<SectionOneReport> change) {
        otherTab.quarter = quarter;
        otherTab.change = change;
    }

    /**
     * Repository del servizio nel test: al primo {@code save} armato fa scrivere prima un'altra transazione sulla
     * stessa consegna, poi salva. Il bean JPA vero resta sotto, quindi conflitti e vincoli sono quelli reali.
     */
    static class ConcurrentWriter implements SectionOneReportRepository {
        private final SectionOneReportRepository real;
        private final TransactionTemplate otherTransaction;
        volatile Consumer<SectionOneReport> change;
        volatile ReportingQuarter quarter;

        ConcurrentWriter(SectionOneReportRepository real, PlatformTransactionManager transactionManager) {
            this.real = real;
            this.otherTransaction = new TransactionTemplate(transactionManager);
            this.otherTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        }

        @Override
        public SectionOneReport save(SectionOneReport report) {
            Consumer<SectionOneReport> pending = change;
            if (pending != null) {
                change = null;
                otherTransaction.executeWithoutResult(status -> {
                    SectionOneReport other = real.findByOrganizationIdAndQuarter(OPT_ALPHA, quarter)
                            .orElseGet(() -> SectionOneReport.draft(OPT_ALPHA, quarter, Map.of(), OTHER_TAB_ACCOUNT, Instant.now()));
                    pending.accept(other);
                    real.save(other);
                });
            }
            return real.save(report);
        }

        @Override
        public Optional<SectionOneReport> findByOrganizationIdAndQuarter(UUID organizationId, ReportingQuarter quarter) {
            return real.findByOrganizationIdAndQuarter(organizationId, quarter);
        }

        @Override
        public List<SectionOneReport> findByOrganizationIdOrderByQuarterDesc(UUID organizationId) {
            return real.findByOrganizationIdOrderByQuarterDesc(organizationId);
        }

        @Override
        public List<SectionOneReport> findByQuarter(ReportingQuarter quarter) {
            return real.findByQuarter(quarter);
        }
    }

    @TestConfiguration
    static class ConcurrentWriterConfiguration {
        @Bean
        @Primary
        ConcurrentWriter concurrentWriter(@Qualifier("jpaSectionOneReportRepository") SectionOneReportRepository real,
                PlatformTransactionManager transactionManager) {
            return new ConcurrentWriter(real, transactionManager);
        }
    }

    private Map<MeasureCategoryKey, Integer> women(int count) {
        return Map.of(new MeasureCategoryKey(measureId, RecipientCategory.DONNE), count);
    }

    private void draftWithWomen(int count) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> repository.save(
                SectionOneReport.draft(OPT_ALPHA, quarter, women(count), OTHER_TAB_ACCOUNT, Instant.now())));
    }

    private MockHttpServletRequestBuilder send(String action, int women) {
        return post("/opt/reporting/section-one/" + action)
                .with(user("operatore-opt").roles(UserRole.OPERATORE_OPT.name())).with(csrf())
                .param("quarter", quarter.code())
                .param("count_" + measureId + "_DONNE", String.valueOf(women));
    }

    private int storedWomen() {
        return repository.findByOrganizationIdAndQuarter(OPT_ALPHA, quarter).orElseThrow()
                .countFor(measureId, RecipientCategory.DONNE);
    }

    @Test
    void aConcurrentIdenticalSubmissionIsShownAsAlreadySent() throws Exception {
        draftWithWomen(5);
        otherTabWritesFirst(report -> report.submit(women(12), OTHER_TAB_ACCOUNT, Instant.now()));

        mvc.perform(send("submit", 12))
                .andExpect(redirectedUrl("/opt/reporting/section-one?quarter=" + quarter.code()))
                .andExpect(flash().attribute("success", "Dati quantitativi del " + quarter.label() + " già inviati."));

        assertThat(storedWomen()).isEqualTo(12);
    }

    @Test
    void aConcurrentFirstSubmissionWithTheSameCountsIsAlsoAlreadySent() throws Exception {
        // Nessuna bozza: le due richieste creano la consegna insieme e la seconda urta il vincolo unico.
        otherTabWritesFirst(report -> report.submit(women(12), OTHER_TAB_ACCOUNT, Instant.now()));

        mvc.perform(send("submit", 12))
                .andExpect(flash().attribute("success", "Dati quantitativi del " + quarter.label() + " già inviati."));

        assertThat(storedWomen()).isEqualTo(12);
    }

    @Test
    void aSubmissionWithDifferentCountsAfterTheDeliveryIsRefused() throws Exception {
        draftWithWomen(5);
        otherTabWritesFirst(report -> report.submit(women(12), OTHER_TAB_ACCOUNT, Instant.now()));

        mvc.perform(send("submit", 30))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString("La consegna dei dati quantitativi del " + quarter.label()
                        + " è già stata inviata e non può essere modificata. I nuovi conteggi non sono stati salvati.")));

        assertThat(storedWomen()).isEqualTo(12);
    }

    @Test
    void aConflictOnTheDraftAsksToCheckAndRetry() throws Exception {
        draftWithWomen(5);
        otherTabWritesFirst(report -> report.updateDraft(women(7), OTHER_TAB_ACCOUNT, Instant.now()));

        mvc.perform(send("draft", 9))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString("Aggiornamento simultaneo rilevato. Verifica i dati e riprova.")));

        assertThat(storedWomen()).isEqualTo(7);
    }

    @Test
    void aConflictWhileSubmittingOverADraftAsksToCheckAndRetry() throws Exception {
        draftWithWomen(5);
        otherTabWritesFirst(report -> report.updateDraft(women(7), OTHER_TAB_ACCOUNT, Instant.now()));

        mvc.perform(send("submit", 12))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aggiornamento simultaneo rilevato. Verifica i dati e riprova.")));

        SectionOneReport stored = repository.findByOrganizationIdAndQuarter(OPT_ALPHA, quarter).orElseThrow();
        assertThat(stored.isSubmitted()).isFalse();
        assertThat(stored.countFor(measureId, RecipientCategory.DONNE)).isEqualTo(7);
    }
}
