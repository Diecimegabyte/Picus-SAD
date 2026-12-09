package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.communications.application.CommunicationService;
import picus.communications.application.CommunicationSummaryView;
import picus.providers.api.ProviderQueryService;
import picus.requests.application.RequestReference;
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/**
 * US-29: il Banco vede da quanto una proposta aspetta, quali sono da sollecitare e manda il promemoria come
 * comunicazione di US-12. Usa gli erogatori demo: OPT Beta, l'Operatore pagato dal Banco e il Centro PICUS.
 */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:promemoria-proposte", "picus.demo.offered-measures=true"})
@AutoConfigureMockMvc
@Transactional
class ProposalReminderFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID CENTRO_PROVIDER = UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final UUID OPT_BETA_PROVIDER = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final UUID OPERATOR_PROVIDER = UUID.fromString("77777777-7777-7777-7777-777777777777");
    static final String NOTE = "Nota riservata della pratica";

    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired ProviderQueryService providers;
    @Autowired CommunicationService communications;
    @Autowired EntityManager entityManager;

    static RequestPostProcessor banco() { return user("operatore-banco").roles("OPERATORE_BANCO"); }

    UUID altro() {
        return catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id();
    }

    UUID requestInProgress() {
        var request = new ServiceRequest(ALPHA, altro(), RecipientType.NUCLEO, NOTE);
        request.takeCharge();
        UUID id = requests.save(request).getId();
        flushAndClear();
        return id;
    }

    void flushAndClear() { entityManager.flush(); entityManager.clear(); }

    String reference(UUID id) { return RequestReference.format(requests.findByIdForBanco(id).orElseThrow().getNumber()); }

    /** Propone la pratica all'erogatore e sposta indietro la proposta di {@code daysAgo} giorni. */
    void proposeDaysAgo(UUID requestId, UUID provider, int daysAgo) throws Exception {
        mvc.perform(post("/banco/requests/" + requestId + "/propose").with(banco()).with(csrf())
                .param("providerId", provider.toString()))
            .andExpect(status().isFound());
        flushAndClear();
        UUID proposal = requests.findByIdForBanco(requestId).orElseThrow().getPendingProposalId();
        entityManager.createNativeQuery("update request_proposals set proposed_at = :date where id = :id")
            .setParameter("date", Instant.now().minus(Duration.ofDays(daysAgo))).setParameter("id", proposal)
            .executeUpdate();
        flushAndClear();
    }

    @BeforeEach void noOtherRequests() {
        assertThat(requests.findOpenForBanco()).isEmpty();
    }

    @Test void onlyTheProposalBeyondTheThresholdIsToRemindInTheBancoList() throws Exception {
        UUID late = requestInProgress();
        proposeDaysAgo(late, OPT_BETA_PROVIDER, 20);
        UUID recent = requestInProgress();
        proposeDaysAgo(recent, OPERATOR_PROVIDER, 0);
        requestInProgress();

        String html = mvc.perform(get("/banco/requests").with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("In lavorazione (3), 1 da sollecitare")))
            .andReturn().getResponse().getContentAsString();

        String lateRow = rowOf(html, reference(late));
        String recentRow = rowOf(html, reference(recent));
        assertThat(lateRow).contains("Proposta in attesa da 20 giorni").contains("Da sollecitare");
        assertThat(recentRow).contains("Proposta in attesa da meno di un giorno").doesNotContain("Da sollecitare");
        assertThat(html).containsOnlyOnce(">Da sollecitare<");

        mvc.perform(get("/banco").with(banco()))
            .andExpect(content().string(containsString("proposta senza risposta da sollecitare")));
    }

    @Test void withinTheThresholdTheDetailShowsTheWaitButNoReminder() throws Exception {
        UUID id = requestInProgress();
        proposeDaysAgo(id, OPT_BETA_PROVIDER, 0);

        mvc.perform(get("/banco/requests/" + id).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("in attesa da meno di un giorno")))
            .andExpect(content().string(containsString("potrai mandargli un promemoria")))
            .andExpect(content().string(not(containsString("Prepara il promemoria"))));
        mvc.perform(get("/banco").with(banco()))
            .andExpect(content().string(not(containsString("da sollecitare"))));
    }

    @Test void theBancoPreparesRereadsAndSendsTheReminderToTheOpt() throws Exception {
        UUID id = requestInProgress();
        proposeDaysAgo(id, OPT_BETA_PROVIDER, 20);
        UUID optBeta = providers.findById(OPT_BETA_PROVIDER).orElseThrow().organizationId();
        String reference = reference(id);
        String title = "Promemoria: proposta per la pratica " + reference + " in attesa di risposta";

        // Criteri 1 e 3: il dettaglio mostra l'attesa e prepara il promemoria con un clic.
        String detail = mvc.perform(get("/banco/requests/" + id).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("in attesa da 20 giorni")))
            .andExpect(content().string(containsString("Prepara il promemoria")))
            .andExpect(content().string(containsString("action=\"/banco/communications/prefill\"")))
            .andExpect(content().string(containsString("name=\"audience\" value=\"OPT_SCELTE\"")))
            .andExpect(content().string(containsString("name=\"selectedIds\" value=\"" + optBeta + "\"")))
            .andReturn().getResponse().getContentAsString();
        String content = hiddenValue(detail, "content");
        // Criterio 4: solo numero della pratica, misura e link; niente nota né dati dell'assistito.
        assertThat(content).contains(reference, "Altro da definire", "/opt/proposals").doesNotContain(NOTE);

        // Il form si apre già compilato con l'OPT spuntata: il Banco lo rilegge.
        mvc.perform(post("/banco/communications/prefill").with(banco()).with(csrf())
                .param("audience", "OPT_SCELTE").param("category", "PROPOSAL_REMINDER")
                .param("title", title).param("content", content).param("selectedIds", optBeta.toString()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("value=\"" + title + "\"")))
            .andExpect(content().string(containsString("Riceveranno la comunicazione 1 destinatario su ")))
            .andExpect(content().string(matchesPattern("(?s).*id=\"select-opt-" + optBeta + "\"[^>]*checked.*")));

        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", title).param("content", content).param("category", "PROPOSAL_REMINDER")
                .param("audience", "OPT_SCELTE").param("selectedIds", optBeta.toString()))
            .andExpect(redirectedUrl("/banco/communications"));

        // Arriva solo all'OPT del candidato, nella sua area comunicazioni.
        assertThat(titles(communications.listForOrganization(optBeta))).contains(title);
        assertThat(titles(communications.listForOrganization(ALPHA))).doesNotContain(title);
        mvc.perform(get("/communications").with(user("operatore-opt-2").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString(title)))
            .andExpect(content().string(containsString("Promemoria Proposta in Attesa")));
        mvc.perform(get("/banco/communications/sent").with(banco()))
            .andExpect(content().string(containsString("1 OPT scelta")));
    }

    @Test void theReminderForAnOperatorGoesToItsAccount() throws Exception {
        UUID id = requestInProgress();
        proposeDaysAgo(id, OPERATOR_PROVIDER, 20);
        UUID account = providers.findById(OPERATOR_PROVIDER).orElseThrow().accountUserId();

        String detail = mvc.perform(get("/banco/requests/" + id).with(banco()))
            .andExpect(content().string(containsString("name=\"audience\" value=\"OPERATORI_SCELTI\"")))
            .andExpect(content().string(containsString("name=\"selectedIds\" value=\"" + account + "\"")))
            .andReturn().getResponse().getContentAsString();
        assertThat(hiddenValue(detail, "content")).contains("/operatore/proposals");
    }

    @Test void theCentroHasNoAccountAndGetsNoReminder() throws Exception {
        UUID id = requestInProgress();
        proposeDaysAgo(id, CENTRO_PROVIDER, 20);

        mvc.perform(get("/banco/requests/" + id).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Da sollecitare")))
            .andExpect(content().string(containsString("non ha un account PICUS")))
            .andExpect(content().string(not(containsString("Prepara il promemoria"))));
    }

    @Test void choosingOptsWithoutTickingAnyIsRefused() throws Exception {
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                .param("title", "Senza OPT").param("content", "Testo").param("category", "PROPOSAL_REMINDER")
                .param("audience", "OPT_SCELTE"))
            .andExpect(status().isOk())
            .andExpect(model().attributeHasFieldErrors("form", "selectedIds"))
            .andExpect(content().string(containsString("Spunta almeno un&#39;OPT")));
        assertThat(titles(communications.listAllForBanco())).doesNotContain("Senza OPT");
    }

    static List<String> titles(List<CommunicationSummaryView> list) {
        return list.stream().map(CommunicationSummaryView::title).toList();
    }

    /** La riga della tabella che contiene il numero della pratica. */
    static String rowOf(String html, String reference) {
        return java.util.Arrays.stream(html.split("<tr")).filter(row -> row.contains(">" + reference + "<"))
            .findFirst().orElseThrow();
    }

    /** Valore di un campo nascosto, con le entità HTML riportate al testo. */
    static String hiddenValue(String html, String name) {
        var matcher = java.util.regex.Pattern.compile("name=\"" + name + "\" value=\"([^\"]*)\"").matcher(html);
        assertThat(matcher.find()).isTrue();
        return org.springframework.web.util.HtmlUtils.htmlUnescape(matcher.group(1));
    }
}
