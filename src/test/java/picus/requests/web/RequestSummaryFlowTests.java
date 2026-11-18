package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.providers.api.ProviderQueryService;
import picus.requests.application.RequestReference;
import picus.requests.domain.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:request-flow")
@AutoConfigureMockMvc
@Transactional
class RequestSummaryFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID BETA_PROVIDER = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final UUID CENTRE = UUID.fromString("44444444-4444-4444-4444-444444444444");
    @Autowired MockMvc mvc;
    @Autowired EntityManager em;
    @Autowired CatalogQueryService catalog;
    @Autowired ProviderQueryService providers;
    @Autowired ServiceRequestRepository requests;
    @Autowired OutcomeNotificationRepository notifications;

    ServiceRequest create() {
        var request = new ServiceRequest(ALPHA, catalog.activeMeasures().get(0).id(), RecipientType.NUCLEO, "Bisogno sintetico");
        em.persist(request); em.flush();
        return request;
    }

    @ParameterizedTest
    @ValueSource(strings = {"55555555-5555-5555-5555-555555555555", "77777777-7777-7777-7777-777777777777", "44444444-4444-4444-4444-444444444444"})
    void requestingOptSeesOnlyTheAcceptedProviderAndOtherOptCannotReadTheSummary(String providerId) throws Exception {
        var request = create(); request.takeCharge();
        UUID refused = providerId.equals(CENTRE.toString()) ? BETA_PROVIDER : CENTRE;
        request.recordProviderRefusal(request.proposeToProvider(refused));
        request.recordAcceptance(request.proposeToProvider(UUID.fromString(providerId)));
        em.flush(); em.clear();
        var accepted = providers.findById(UUID.fromString(providerId)).orElseThrow();
        var hidden = providers.findById(refused).orElseThrow();
        mvc.perform(get("/opt/requests/" + request.getId()).with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Erogatore che ha accettato")))
            .andExpect(content().string(containsString(accepted.displayName())))
            .andExpect(content().string(containsString(accepted.municipality())))
            .andExpect(content().string(not(containsString(hidden.displayName()))))
            .andExpect(content().string(not(containsString("Storico delle proposte"))));
        mvc.perform(get("/opt/requests/" + request.getId()).with(user("operatore-opt-2").roles("OPERATORE_OPT")))
            .andExpect(status().isNotFound())
            .andExpect(content().string(not(containsString(accepted.displayName()))));
    }

    @Test void pendingOrRejectedRequestDoesNotRevealTheCandidate() throws Exception {
        var request = create(); request.takeCharge(); request.proposeToProvider(BETA_PROVIDER);
        for (boolean rejected : new boolean[]{false, true}) {
            if (rejected) request.reject(null);
            mvc.perform(get("/opt/requests/" + request.getId()).with(user("operatore-opt").roles("OPERATORE_OPT")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Erogatore che ha accettato"))))
                .andExpect(content().string(not(containsString("OPT Beta"))));
        }
    }

    @Test void allFourOptSectionsContainOnlyTheirOwnStatusAndKeepEmptySections() throws Exception {
        var submitted = create();
        var working = create(); working.takeCharge();
        var accepted = create(); accepted.takeCharge(); accepted.recordAcceptance(accepted.proposeToProvider(CENTRE));
        var rejected = create(); rejected.takeCharge(); rejected.reject(null);
        String html = mvc.perform(get("/opt/requests").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        for (var request : new ServiceRequest[]{submitted, working, accepted, rejected}) {
            String section = html.split("<h2 id=\"sez-" + request.getStatus().name() + "\">")[1].split("</section>")[0];
            assertThat(section).contains("href=\"/opt/requests/" + request.getId() + "\"");
            for (var other : new ServiceRequest[]{submitted, working, accepted, rejected}) {
                if (other != request) assertThat(section).doesNotContain(other.getId().toString());
            }
        }
        assertThat(html).contains("aria-label=\"Richieste per stato\"");
        mvc.perform(get("/opt/requests").with(user("operatore-opt-2").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("sez-ACCETTATA")))
            .andExpect(content().string(containsString("Nessuna richiesta.")))
            .andExpect(content().string(not(containsString(submitted.getId().toString()))));
    }

    @Test void persistentNumberIsUniqueStableAndTheSameAcrossAreasAndNotifications() throws Exception {
        var request = create(); Long number = request.getNumber(); UUID id = request.getId();
        assertThat(number).isPositive();
        var another = create(); assertThat(another.getNumber()).isGreaterThan(number);
        request.takeCharge(); request.recordAcceptance(request.proposeToProvider(CENTRE));
        notifications.save(OutcomeNotification.forRequest(request));
        em.flush(); em.clear();
        assertThat(requests.findByIdAndOrganizationId(id, ALPHA).orElseThrow().getNumber()).isEqualTo(number);
        String reference = RequestReference.format(number);
        for (String path : new String[]{"/opt/requests", "/opt/requests/" + id, "/opt/notifications", "/banco/requests", "/banco/requests/" + id}) {
            String account = path.startsWith("/banco") ? "operatore-banco" : "operatore-opt";
            String role = path.startsWith("/banco") ? "OPERATORE_BANCO" : "OPERATORE_OPT";
            String html = mvc.perform(get(path).with(user(account).roles(role)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            String visible = html.replaceAll("(?s)<[^>]*>", " ");
            assertThat(visible).contains(reference);
            assertThat(visible).doesNotContain(id.toString());
        }
    }
}
