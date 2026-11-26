package picus.reporting.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import picus.catalog.api.CatalogQueryService;
import picus.reporting.application.SaveSectionOneCommand;
import picus.reporting.application.SectionOneService;
import picus.reporting.application.SubmitSectionOneResult;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReportRepository;

/**
 * Invii concorrenti dello stesso trimestre da parte della stessa OPT (ADR-011):
 * una sola consegna viene confermata e i dati originali restano integri.
 *
 * <p>Senza {@code @Transactional}: ogni chiamata gira nella sua transazione, come richieste HTTP parallele.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:reporting-s1-concurrency")
class SectionOneConcurrencyTests {

    private static final UUID OPT_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    private SectionOneService sectionOneService;

    @Autowired
    private SectionOneReportRepository repository;

    @Autowired
    private CatalogQueryService catalog;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void concurrentSubmissionsKeepSingleDeliveryAndOriginalCounts() throws Exception {
        UUID measureId = catalog.activeMeasures().get(0).id();
        ReportingQuarter quarter = ReportingQuarter.current().previous();

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("operatore-opt", null, "ROLE_OPERATORE_OPT"));
        sectionOneService.saveDraftForCurrentOpt(new SaveSectionOneCommand(
                quarter, Map.of(measureId, Map.of(SectionOneCategory.DONNE, 11))));
        SecurityContextHolder.clearContext();

        int threads = 4;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<Boolean>> outcomes = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                int count = 20 + i;
                outcomes.add(pool.submit(() -> {
                    SecurityContextHolder.getContext().setAuthentication(
                            new TestingAuthenticationToken("operatore-opt", null, "ROLE_OPERATORE_OPT"));
                    try {
                        start.await();
                        SubmitSectionOneResult result = sectionOneService.submitForCurrentOpt(
                                new SaveSectionOneCommand(
                                        quarter, Map.of(measureId, Map.of(SectionOneCategory.DONNE, count))));
                        return result.newlySubmitted();
                    } catch (OptimisticLockingFailureException | IllegalStateException conflict) {
                        return false;
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                }));
            }
            start.countDown();
            pool.shutdown();
            assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        } finally {
            pool.shutdownNow();
        }

        int winners = 0;
        for (Future<Boolean> outcome : outcomes) {
            if (Boolean.TRUE.equals(outcome.get())) {
                winners++;
            }
        }
        assertThat(winners).isEqualTo(1);

        SectionOneReport stored = repository.findByOrganizationIdAndQuarter(OPT_ALPHA, quarter).orElseThrow();
        assertThat(stored.isSubmitted()).isTrue();
        assertThat(stored.getSubmittedAt()).isNotNull();
        assertThat(stored.countFor(measureId, SectionOneCategory.DONNE)).isBetween(20, 23);
    }
}
