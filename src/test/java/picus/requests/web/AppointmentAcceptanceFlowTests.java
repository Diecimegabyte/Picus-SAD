package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.domain.*;

/**
 * US-36: l'erogatore accetta la proposta e fissa l'appuntamento nello stesso modulo; il Banco lo fa per il Centro
 * PICUS; una richiesta già accettata senza appuntamento risulta «Da fissare». Account ed erogatori demo.
 */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:appointment-acceptance", "picus.demo.offered-measures=true"})
@AutoConfigureMockMvc
@Transactional
class AppointmentAcceptanceFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OPT_BETA_PROVIDER = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final UUID CENTRO = UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final ZoneId ROME = ZoneId.of("Europe/Rome");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired EntityManager entityManager;
    UUID requestId;

    @BeforeEach void createRequest() {
        UUID altro = catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id();
        var request = new ServiceRequest(ALPHA, altro, RecipientType.NUCLEO, "Nota della pratica");
        request.takeCharge();
        requestId = requests.save(request).getId();
        flushAndClear();
    }

    void flushAndClear() { entityManager.flush(); entityManager.clear(); }

    ServiceRequest reload() { return requests.findByIdForBanco(requestId).orElseThrow(); }

    static RequestPostProcessor beta() { return user("operatore-opt-2").roles("OPERATORE_OPT"); }
    static RequestPostProcessor alpha() { return user("operatore-opt").roles("OPERATORE_OPT"); }
    static RequestPostProcessor banco() { return user("operatore-banco").roles("OPERATORE_BANCO"); }

    static String inDays(int days) { return LocalDate.now(ROME).plusDays(days).toString(); }

    UUID propose(UUID provider) throws Exception {
        mvc.perform(post("/banco/requests/" + requestId + "/propose").with(banco()).with(csrf())
                .param("providerId", provider.toString()))
            .andExpect(status().isFound());
        flushAndClear();
        return reload().getPendingProposalId();
    }

    String acceptPath(UUID proposal) { return "/opt/proposals/" + requestId + "/" + proposal + "/accept"; }

    MockHttpServletRequestBuilder remote(String path) {
        return post(path).with(csrf()).param("date", inDays(5)).param("time", "15:45").param("mode", "A_DISTANZA")
            .param("videoLink", "https://meet.example.org/picus");
    }

    @Test void acceptPageShowsTheRequestTheFormAndThePrivacyNote() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(get("/opt/proposals").with(beta()))
            .andExpect(content().string(containsString("href=\"" + acceptPath(proposal) + "\"")));
        mvc.perform(get(acceptPath(proposal)).with(beta()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Accetta e fissa l&#39;appuntamento")))
            .andExpect(content().string(containsString("Nota della pratica")))
            .andExpect(content().string(containsString("type=\"date\"")))
            .andExpect(content().string(containsString("non inserire nomi, codici fiscali")))
            .andExpect(content().string(containsString("data-mode-fields=\"IN_PRESENZA\"")))
            .andExpect(content().string(containsString("data-mode-fields=\"A_DISTANZA\"")))
            .andExpect(content().string(containsString("/js/appuntamento-form.js")));
    }

    @Test void inPersonAcceptanceSavesAppointmentInItalianTime() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(post(acceptPath(proposal)).with(beta()).with(csrf()).param("date", inDays(3)).param("time", "10:30")
                .param("mode", "IN_PRESENZA").param("place", "Sede OPT Beta, primo piano").param("contactPerson", "Sportello accoglienza")
                .param("videoLink", "https://scartato.example"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/opt/proposals"))
            .andExpect(flash().attribute("success", "Proposta accettata e appuntamento fissato."));
        flushAndClear();
        var stored = reload();
        assertThat(stored.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(stored.getAppointment()).hasValueSatisfying(appointment -> {
            assertThat(appointment.getStartsAt().atZone(ROME).toLocalDateTime())
                .isEqualTo(LocalDate.now(ROME).plusDays(3).atTime(10, 30));
            assertThat(appointment.getMode()).isEqualTo(AppointmentMode.IN_PRESENZA);
            assertThat(appointment.getPlace()).isEqualTo("Sede OPT Beta, primo piano");
            assertThat(appointment.getVideoLink()).isNull();
            assertThat(appointment.getProviderId()).isEqualTo(OPT_BETA_PROVIDER);
        });
        mvc.perform(get("/opt/requests").with(beta()))
            .andExpect(content().string(containsString("In presenza")))
            .andExpect(content().string(not(containsString("Da fissare"))));
    }

    @Test void remoteAcceptanceSavesTheLinkAndTheBancoSeesIt() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(remote(acceptPath(proposal)).with(beta())).andExpect(status().isFound());
        flushAndClear();
        assertThat(reload().getAppointment()).map(Appointment::getVideoLink).hasValue("https://meet.example.org/picus");
        mvc.perform(get("/banco/requests/" + requestId).with(banco()))
            .andExpect(content().string(containsString("A distanza")))
            .andExpect(content().string(containsString("href=\"https://meet.example.org/picus\" target=\"_blank\" rel=\"noopener noreferrer\"")));
    }

    @Test void pastDateKeepsTheFormAndSavesNothing() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(post(acceptPath(proposal)).with(beta()).with(csrf()).param("date", inDays(-1)).param("time", "10:00")
                .param("mode", "IN_PRESENZA").param("place", "Sede conservata").param("contactPerson", "Referente conservato"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Scegliere una data e un&#39;ora future.")))
            .andExpect(content().string(containsString("value=\"Sede conservata\"")))
            .andExpect(content().string(containsString("id=\"date\"")));
        flushAndClear();
        var stored = reload();
        assertThat(stored.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(stored.getPendingProposalId()).isEqualTo(proposal);
        assertThat(stored.getAppointment()).isEmpty();
    }

    @Test void missingFieldsAreAllShownNextToTheirField() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(post(acceptPath(proposal)).with(beta()).with(csrf()).param("mode", "IN_PRESENZA"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("id=\"date-error\"")))
            .andExpect(content().string(containsString("id=\"time-error\"")))
            .andExpect(content().string(containsString("id=\"place-error\"")))
            .andExpect(content().string(containsString("id=\"contactPerson-error\"")))
            .andExpect(content().string(containsString("aria-invalid=\"true\"")));
        mvc.perform(post(acceptPath(proposal)).with(beta()).with(csrf()).param("date", inDays(2)).param("time", "9:00 di sera")
                .param("mode", "A_DISTANZA").param("videoLink", "http://non-sicuro.example"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("id=\"time-error\"")));
        mvc.perform(post(acceptPath(proposal)).with(beta()).with(csrf()).param("date", inDays(2)).param("time", "09:00")
                .param("mode", "A_DISTANZA").param("videoLink", "http://non-sicuro.example"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("inizia con https://")));
        flushAndClear();
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
    }

    @Test void missingHourOfDaylightSavingIsRejectedNextToTheTime() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        // 28 marzo 2027: in Italia le 02:00 diventano le 03:00, quindi le 02:30 non esistono.
        mvc.perform(post(acceptPath(proposal)).with(beta()).with(csrf()).param("date", "2027-03-28").param("time", "02:30")
                .param("mode", "IN_PRESENZA").param("place", "Sede").param("contactPerson", "Sportello accoglienza"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("id=\"time-error\"")))
            .andExpect(content().string(containsString("passaggio all&#39;ora legale")));
        flushAndClear();
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(reload().getAppointment()).isEmpty();
    }

    @Test void linkWithAFiscalCodeIsRejectedAndNothingIsSaved() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(post(acceptPath(proposal)).with(beta()).with(csrf()).param("date", inDays(4)).param("time", "11:00")
                .param("mode", "A_DISTANZA").param("videoLink", "https://meet.example.org/room?assistito=RSSMRA85T10A562S"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("id=\"videoLink-error\"")))
            .andExpect(content().string(containsString("codici fiscali")));
        flushAndClear();
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(reload().getAppointment()).isEmpty();
    }

    @Test void invalidFormOnAnAnsweredProposalGoesBackToTheList() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(remote(acceptPath(proposal)).with(beta())).andExpect(status().isFound());
        flushAndClear();
        // Modulo incompleto inviato da una seconda scheda: niente pagina d'errore, si torna all'elenco.
        mvc.perform(post(acceptPath(proposal)).with(beta()).with(csrf()).param("mode", "IN_PRESENZA"))
            .andExpect(status().isFound()).andExpect(redirectedUrl("/opt/proposals"))
            .andExpect(flash().attributeExists("error"));
    }

    @Test void anotherProviderGetsNotFoundAndNothingChanges() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(get(acceptPath(proposal)).with(alpha())).andExpect(status().isNotFound());
        mvc.perform(remote(acceptPath(proposal)).with(alpha())).andExpect(status().isNotFound());
        mvc.perform(get("/opt/proposals/" + UUID.randomUUID() + "/" + proposal + "/accept").with(beta()))
            .andExpect(status().isNotFound());
        flushAndClear();
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
    }

    @Test void answeredProposalSendsBackToTheListWithAMessage() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(remote(acceptPath(proposal)).with(beta())).andExpect(status().isFound());
        flushAndClear();
        mvc.perform(get(acceptPath(proposal)).with(beta()))
            .andExpect(status().isFound()).andExpect(redirectedUrl("/opt/proposals"))
            .andExpect(flash().attributeExists("error"));
        mvc.perform(remote(acceptPath(proposal)).with(beta()))
            .andExpect(status().isFound()).andExpect(flash().attributeExists("error"));
    }

    @Test void bancoRecordsCentroAcceptanceWithTheAppointment() throws Exception {
        UUID proposal = propose(CENTRO);
        mvc.perform(get("/banco/requests/" + requestId).with(banco()))
            .andExpect(content().string(containsString("/banco/requests/" + requestId + "/accept?proposalId=" + proposal)));
        mvc.perform(get("/banco/requests/" + requestId + "/accept").param("proposalId", proposal.toString()).with(banco()))
            .andExpect(status().isOk()).andExpect(content().string(containsString("Centro PICUS")));
        mvc.perform(remote("/banco/requests/" + requestId + "/accept").param("proposalId", proposal.toString()).with(banco()))
            .andExpect(status().isFound()).andExpect(redirectedUrl("/banco/requests/" + requestId));
        flushAndClear();
        assertThat(reload().getAppointment()).map(Appointment::getProviderId).hasValue(CENTRO);
        // Modulo incompleto da una seconda scheda dopo l'accettazione: si torna al dettaglio, senza errore 500.
        mvc.perform(post("/banco/requests/" + requestId + "/accept").param("proposalId", proposal.toString())
                .with(banco()).with(csrf()).param("mode", "A_DISTANZA"))
            .andExpect(status().isFound()).andExpect(redirectedUrl("/banco/requests/" + requestId))
            .andExpect(flash().attributeExists("error"));
    }

    @Test void bancoCannotAcceptForAProviderWithAnAccount() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(get("/banco/requests/" + requestId + "/accept").param("proposalId", proposal.toString()).with(banco()))
            .andExpect(status().isFound()).andExpect(flash().attribute("error", "Questo candidato risponde dal proprio account."));
        mvc.perform(remote("/banco/requests/" + requestId + "/accept").param("proposalId", proposal.toString()).with(banco()))
            .andExpect(status().isFound()).andExpect(flash().attributeExists("error"));
        flushAndClear();
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
    }

    /** Richiesta accettata prima di US-36: risulta «Da fissare» e l'erogatore la completa una volta sola. */
    @Test void acceptedWithoutAppointmentIsToScheduleByItsProvider() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        var request = reload();
        request.recordAcceptance(proposal);
        requests.save(request);
        flushAndClear();
        String path = "/opt/assigned/" + requestId + "/appointment";

        mvc.perform(get("/opt/requests").with(beta()))
            .andExpect(content().string(containsString("Da fissare")))
            .andExpect(content().string(containsString("href=\"" + path + "\"")));
        mvc.perform(get("/banco/requests/" + requestId).with(banco()))
            .andExpect(content().string(containsString("Appuntamento da fissare")))
            .andExpect(content().string(containsString("Lo fissa l'erogatore dal proprio account.")));
        mvc.perform(get(path).with(alpha())).andExpect(status().isNotFound());
        mvc.perform(get("/banco/requests/" + requestId + "/appointment").with(banco()))
            .andExpect(status().isFound()).andExpect(flash().attributeExists("error"));
        mvc.perform(get(path).with(beta())).andExpect(status().isOk())
            .andExpect(content().string(containsString("Fissa l&#39;appuntamento")));

        mvc.perform(remote(path).with(beta()))
            .andExpect(status().isFound()).andExpect(redirectedUrl("/opt/requests"));
        flushAndClear();
        assertThat(reload().getAppointment()).isPresent();
        mvc.perform(remote(path).with(beta()))
            .andExpect(status().isFound()).andExpect(flash().attributeExists("error"));
        mvc.perform(get(path).with(beta())).andExpect(status().isFound());
    }

    @Test void bancoSchedulesForCentroAfterAcceptance() throws Exception {
        UUID proposal = propose(CENTRO);
        var request = reload();
        request.recordAcceptance(proposal);
        requests.save(request);
        flushAndClear();
        String path = "/banco/requests/" + requestId + "/appointment";

        mvc.perform(get("/banco/requests/" + requestId).with(banco()))
            .andExpect(content().string(containsString("href=\"" + path + "\"")));
        mvc.perform(post(path).with(banco()).with(csrf()).param("mode", "A_DISTANZA").param("date", inDays(1)).param("time", "08:00"))
            .andExpect(status().isOk()).andExpect(content().string(containsString("id=\"videoLink-error\"")));
        mvc.perform(remote(path).with(banco())).andExpect(status().isFound()).andExpect(redirectedUrl("/banco/requests/" + requestId));
        flushAndClear();
        assertThat(reload().getAppointment()).map(Appointment::getProviderId).hasValue(CENTRO);
        // Modulo incompleto da una seconda scheda dopo che l'appuntamento è fissato: si torna al dettaglio.
        mvc.perform(post(path).with(banco()).with(csrf()).param("mode", "A_DISTANZA"))
            .andExpect(status().isFound()).andExpect(redirectedUrl("/banco/requests/" + requestId))
            .andExpect(flash().attributeExists("error"));
    }

    @Test void operatorAreaUsesItsOwnPaths() throws Exception {
        mvc.perform(get("/operatore/assigned/" + requestId + "/appointment")
                .with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")))
            .andExpect(status().isNotFound());
        mvc.perform(get("/operatore/assigned/" + requestId + "/appointment").with(beta()))
            .andExpect(status().isForbidden());
    }
}
