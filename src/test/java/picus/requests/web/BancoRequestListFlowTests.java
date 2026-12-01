package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:banco-lista")
@AutoConfigureMockMvc
@Transactional
class BancoRequestListFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final Pattern UUID_TEXT = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired EntityManager em;
    @Autowired ServiceRequestRepository repository;

    UUID queued(Instant created) {
        var request = new ServiceRequest(ALPHA, catalog.activeMeasures().get(0).id(), RecipientType.SINGOLO, "Nota di prova");
        em.persist(request); em.flush();
        UUID id = request.getId();
        em.createNativeQuery("update service_requests set created_at = :date where id = :id")
            .setParameter("date", created).setParameter("id", id).executeUpdate();
        em.clear(); return id;
    }

    /** Testo visibile: tolti tag e attributi, quindi anche gli href e i token nascosti. */
    static String visibleText(String html) {
        return html.replaceAll("(?s)<[^>]*>", " ");
    }

    String reference(UUID id) {
        return picus.requests.application.RequestReference.format(repository.findByIdForBanco(id).orElseThrow().getNumber());
    }

    @Test void listShowsFourSectionsWithoutUuidAndOpensOnlyTheHeadOfTheQueue() throws Exception {
        UUID taken = queued(Instant.parse("2025-12-31T10:00:00Z"));
        UUID first = queued(Instant.parse("2026-01-01T12:00:00Z"));
        UUID second = queued(Instant.parse("2026-01-01T12:01:00Z"));
        mvc.perform(post("/banco/requests/" + taken + "/take-charge")
            .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()))
            .andExpect(status().isFound());

        String html = mvc.perform(get("/banco/requests").with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("<h2 id=\"sez-inviate\">Inviate (in coda)</h2>")))
            .andExpect(content().string(containsString("<h2 id=\"sez-lavorazione\">In lavorazione</h2>")))
            .andExpect(content().string(containsString("<h2 id=\"sez-accettate\">Accettate</h2>")))
            .andExpect(content().string(containsString("<h2 id=\"sez-rifiutate\">Rifiutate</h2>")))
            .andExpect(content().string(containsString("Nessuna richiesta.")))
            .andExpect(content().string(containsString("href=\"/banco/requests/" + first + "\"")))
            .andExpect(content().string(containsString("In coda, posizione 2")))
            .andExpect(content().string(containsString("Prendi in carico")))
            .andExpect(content().string(containsString("/banco/requests/" + first + "/take-charge")))
            .andExpect(content().string(not(containsString("href=\"/banco/requests/" + second + "\""))))
            .andReturn().getResponse().getContentAsString();

        assertThat(UUID_TEXT.matcher(visibleText(html)).find()).isFalse();
        assertThat(visibleText(html)).contains("Apri " + reference(first)).contains("Apri " + reference(taken));
    }

    @Test void rejectedWithoutProposalsBeyondTheLimitStayReachable() throws Exception {
        Instant start = Instant.parse("2020-01-01T00:00:00Z");
        UUID oldest = null;
        // Una più del limite dell'elenco (50), tutte rifiutate dal Banco senza proposte.
        for (int i = 0; i <= 50; i++) {
            UUID id = queued(start.plusSeconds(i));
            var request = em.find(ServiceRequest.class, id);
            request.takeCharge(); request.reject("Chiusura fittizia");
            em.flush(); em.clear();
            if (oldest == null) { oldest = id; }
        }
        String link = "href=\"/banco/requests/" + oldest + "\"";
        var banco = user("operatore-banco").roles("OPERATORE_BANCO");

        mvc.perform(get("/banco/requests").with(banco))
            .andExpect(content().string(not(containsString(link))))
            .andExpect(content().string(containsString("href=\"/banco/requests/closed?esito=rifiutate\"")));
        mvc.perform(get("/banco/requests/closed").param("esito", "rifiutate").with(banco))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString(link))))
            .andExpect(content().string(containsString("pagina=1")));
        mvc.perform(get("/banco/requests/closed").param("esito", "rifiutate").param("pagina", "1").with(banco))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString(link)))
            .andExpect(content().string(containsString("pagina=0")));
        mvc.perform(get("/banco/requests/closed").param("pagina", String.valueOf(Integer.MAX_VALUE)).with(banco))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nessuna richiesta.")));
        mvc.perform(get("/banco/requests/closed").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isForbidden());
    }

    @Test void nonHeadSubmittedRequestRedirectsToTheListWithTheMessage() throws Exception {
        queued(Instant.parse("2026-01-01T12:00:00Z"));
        UUID second = queued(Instant.parse("2026-01-01T12:01:00Z"));
        mvc.perform(get("/banco/requests/" + second).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/banco/requests"))
            .andExpect(flash().attribute("error", "Si apre solo la prima richiesta in coda."));
    }

    @Test void theMessageIsShownOnTheList() throws Exception {
        mvc.perform(get("/banco/requests").flashAttr("error", "Si apre solo la prima richiesta in coda.")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Si apre solo la prima richiesta in coda.")));
    }

    @Test void headAndInProgressDetailsStayOpenWithoutUuidInTheText() throws Exception {
        UUID taken = queued(Instant.parse("2025-12-31T10:00:00Z"));
        UUID first = queued(Instant.parse("2026-01-01T12:00:00Z"));
        mvc.perform(post("/banco/requests/" + taken + "/take-charge")
            .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()));
        for (UUID id : new UUID[]{first, taken}) {
            String html = mvc.perform(get("/banco/requests/" + id).with(user("operatore-banco").roles("OPERATORE_BANCO")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
            assertThat(UUID_TEXT.matcher(visibleText(html)).find()).isFalse();
        }
        mvc.perform(get("/banco/requests/" + first).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(content().string(containsString(reference(first))));
    }

    @Test void deskOffersToTakeChargeTheHeadOfTheQueue() throws Exception {
        UUID first = queued(Instant.parse("2026-01-01T12:00:00Z"));
        mvc.perform(get("/banco").with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Da fare")))
            .andExpect(content().string(containsString("Prendi in carico")))
            .andExpect(content().string(containsString("/banco/requests/" + first + "/take-charge")));
    }

    @Test void menuShowsTheQueueCountWhenAnOptSubmits() throws Exception {
        UUID measure = catalog.activeMeasures().get(0).id();
        mvc.perform(post("/opt/requests").with(user("operatore-opt").roles("OPERATORE_OPT")).with(csrf())
                .param("measureId", measure.toString()).param("recipientType", "SINGOLO")
                .param("note", "Richiesta per il menu"))
            .andExpect(status().isFound());

        mvc.perform(get("/banco/requests").with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("class=\"badge\"")))
            .andExpect(content().string(containsString("da gestire")));
    }

    @Test void takeChargeAsksForConfirmationAndConfirmsWithAFlash() throws Exception {
        UUID first = queued(Instant.parse("2026-01-01T12:00:00Z"));
        mvc.perform(get("/banco/requests/" + first).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("data-confirm=\"La richiesta passerà a In lavorazione.\"")));

        mvc.perform(post("/banco/requests/" + first + "/take-charge")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()))
            .andExpect(status().isFound())
            .andExpect(flash().attribute("success", "Richiesta presa in carico."));
    }
}
