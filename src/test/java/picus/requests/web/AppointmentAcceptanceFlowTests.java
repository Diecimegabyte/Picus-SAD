package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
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
import picus.identity.domain.Role;
import picus.requests.domain.*;

/**
 * US-42 (corregge US-36): l'erogatore accetta senza appuntamento, la richiesta risulta «Da fissare» e lo fissa il
 * Banco, per qualunque erogatore; OPT richiedente ed erogatore ricevono una notifica interna. Per il Centro PICUS il
 * Banco registra ancora accettazione e appuntamento insieme. Account ed erogatori demo.
 */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:appointment-acceptance", "picus.demo.offered-measures=true",
    "picus.demo.requests=false"})
@AutoConfigureMockMvc
@Transactional
class AppointmentAcceptanceFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OPT_BETA_PROVIDER = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final UUID CENTRO = UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final UUID OPERATOR_PROVIDER = UUID.fromString("77777777-7777-7777-7777-777777777777");
    static final ZoneId ROME = ZoneId.of("Europe/Rome");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired EntityManager entityManager;
    @Autowired AppointmentNotificationRepository appointmentNotifications;
    @Autowired picus.identity.domain.UserAccountRepository accounts;
    @Autowired picus.requests.application.RequestsAppointmentPrivacyParticipant appointmentPrivacy;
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
    static RequestPostProcessor operator() { return user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO"); }

    static String inDays(int days) { return LocalDate.now(ROME).plusDays(days).toString(); }

    UUID propose(UUID provider) throws Exception {
        mvc.perform(post("/banco/requests/" + requestId + "/propose").with(banco()).with(csrf())
                .param("providerId", provider.toString()))
            .andExpect(status().isFound());
        flushAndClear();
        return reload().getPendingProposalId();
    }

    /** OPT Beta accetta dal proprio account, senza appuntamento. */
    void acceptedByBeta() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(post(acceptPath("/opt", proposal)).with(beta()).with(csrf())).andExpect(status().isFound());
        flushAndClear();
    }

    String acceptPath(String base, UUID proposal) { return base + "/proposals/" + requestId + "/" + proposal + "/accept"; }

    String schedulePath() { return "/banco/requests/" + requestId + "/appointment"; }

    MockHttpServletRequestBuilder remote(String path) {
        return post(path).with(csrf()).param("date", inDays(5)).param("time", "15:45").param("mode", "A_DISTANZA")
            .param("videoLink", "https://meet.example.org/picus");
    }

    MockHttpServletRequestBuilder inPerson(String path) {
        return post(path).with(csrf()).param("date", inDays(3)).param("time", "10:30").param("mode", "IN_PRESENZA")
            .param("place", "Sede OPT Beta, primo piano").param("contactPerson", "Sportello accoglienza, 081 000000")
            .param("videoLink", "https://scartato.example");
    }

    @Test void providerAcceptsWithoutAppointmentAndTheRequestIsToSchedule() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(get("/opt/proposals").with(beta()))
            .andExpect(content().string(containsString("action=\"" + acceptPath("/opt", proposal) + "\"")))
            .andExpect(content().string(containsString("Accetti la richiesta: il Banco fisserà")));
        mvc.perform(post(acceptPath("/opt", proposal)).with(beta()).with(csrf()))
            .andExpect(status().isFound()).andExpect(redirectedUrl("/opt/proposals"))
            .andExpect(flash().attribute("success",
                "Proposta accettata. Il Banco fisserà l'appuntamento: riceverai una notifica con data e ora."));
        flushAndClear();
        var stored = reload();
        assertThat(stored.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(stored.getAppointment()).isEmpty();

        mvc.perform(get("/opt/requests").with(beta()))
            .andExpect(content().string(containsString("Da fissare")))
            .andExpect(content().string(containsString("Lo fissa il Banco")))
            .andExpect(content().string(not(containsString("/appointment\""))));
        mvc.perform(get("/opt/assigned/" + requestId).with(beta()))
            .andExpect(content().string(containsString("Appuntamento da fissare")))
            .andExpect(content().string(containsString("Lo fissa il Banco")));
        mvc.perform(get("/banco/requests/" + requestId).with(banco()))
            .andExpect(content().string(containsString("Appuntamento da fissare")))
            .andExpect(content().string(containsString("href=\"" + schedulePath() + "\"")));
        // Rispondere di nuovo alla stessa proposta riporta all'elenco con un messaggio.
        mvc.perform(post(acceptPath("/opt", proposal)).with(beta()).with(csrf()))
            .andExpect(status().isFound()).andExpect(flash().attributeExists("error"));
    }

    @Test void anotherProviderCannotAcceptAndNothingChanges() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(post(acceptPath("/opt", proposal)).with(alpha()).with(csrf())).andExpect(status().isNotFound());
        flushAndClear();
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
    }

    @Test void providersNoLongerHaveTheSchedulePage() throws Exception {
        acceptedByBeta();
        mvc.perform(get("/opt/assigned/" + requestId + "/appointment").with(beta())).andExpect(status().isNotFound());
        mvc.perform(remote("/opt/assigned/" + requestId + "/appointment").with(beta())).andExpect(status().isNotFound());
        mvc.perform(get("/operatore/assigned/" + requestId + "/appointment").with(operator())).andExpect(status().isNotFound());
        mvc.perform(remote("/operatore/assigned/" + requestId + "/appointment").with(operator())).andExpect(status().isNotFound());
        flushAndClear();
        assertThat(reload().getAppointment()).isEmpty();
    }

    @Test void bancoSchedulesForAnOptProviderAndBothOptsAreNotified() throws Exception {
        acceptedByBeta();
        mvc.perform(get(schedulePath()).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Fissa l&#39;appuntamento")))
            .andExpect(content().string(containsString("Nota della pratica")))
            .andExpect(content().string(containsString("Referente e recapito")))
            .andExpect(content().string(containsString("non inserire nomi, codici fiscali")))
            .andExpect(content().string(containsString("/js/appuntamento-form.js")));
        mvc.perform(inPerson(schedulePath()).with(banco()))
            .andExpect(status().isFound()).andExpect(redirectedUrl("/banco/requests/" + requestId))
            .andExpect(flash().attribute("success", "Appuntamento fissato. L'OPT richiedente e l'erogatore ricevono una notifica."));
        flushAndClear();
        assertThat(reload().getAppointment()).hasValueSatisfying(appointment -> {
            assertThat(appointment.getStartsAt().atZone(ROME).toLocalDateTime())
                .isEqualTo(LocalDate.now(ROME).plusDays(3).atTime(10, 30));
            assertThat(appointment.getMode()).isEqualTo(AppointmentMode.IN_PRESENZA);
            assertThat(appointment.getContactPerson()).isEqualTo("Sportello accoglienza, 081 000000");
            assertThat(appointment.getVideoLink()).isNull();
            assertThat(appointment.getProviderId()).isEqualTo(OPT_BETA_PROVIDER);
        });

        String when = LocalDate.now(ROME).plusDays(3).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " 10:30";
        mvc.perform(get("/opt/notifications").with(alpha()))
            .andExpect(content().string(containsString("Appuntamento del " + when)))
            .andExpect(content().string(containsString("href=\"/opt/requests/" + requestId + "\"")))
            .andExpect(model().attribute("unseenCount", 2L));
        mvc.perform(get("/opt/notifications").with(beta()))
            .andExpect(content().string(containsString("Appuntamento del " + when)))
            .andExpect(content().string(containsString("href=\"/opt/assigned/" + requestId + "\"")))
            .andExpect(content().string(not(containsString("href=\"/opt/requests/" + requestId + "\""))));
        mvc.perform(get("/opt/assigned/" + requestId).with(beta()))
            .andExpect(content().string(containsString("Referente e recapito")))
            .andExpect(content().string(containsString("Sportello accoglienza, 081 000000")));
        // Fissato una volta sola: un secondo invio torna al dettaglio con un messaggio.
        mvc.perform(remote(schedulePath()).with(banco()))
            .andExpect(status().isFound()).andExpect(flash().attributeExists("error"));
        mvc.perform(get(schedulePath()).with(banco())).andExpect(status().isFound());
    }

    @Test void bancoMovesAndCancelsFutureAppointmentAndBothPartiesAreNotified() throws Exception {
        acceptedByBeta();
        mvc.perform(inPerson(schedulePath()).with(banco()))
            .andExpect(status().isFound()).andExpect(flash().attributeExists("success"));
        flushAndClear();

        String editPath = "/banco/requests/" + requestId + "/appointment/edit";
        mvc.perform(get(editPath).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Sposta l&#39;appuntamento")));
        mvc.perform(post(editPath).with(banco()).with(csrf())
                .param("date", inDays(4)).param("time", "16:15").param("mode", "A_DISTANZA")
                .param("videoLink", "https://meet.example.org/spostato"))
            .andExpect(status().isFound())
            .andExpect(flash().attributeExists("success"));
        flushAndClear();

        mvc.perform(get("/opt/notifications").with(alpha()))
            .andExpect(content().string(containsString("Appuntamento spostato")));
        mvc.perform(get("/opt/notifications").with(beta()))
            .andExpect(content().string(containsString("Appuntamento spostato")));

        mvc.perform(post("/banco/requests/" + requestId + "/appointment/cancel").with(banco()).with(csrf())
                .param("reason", "Imprevisto erogatore"))
            .andExpect(status().isFound())
            .andExpect(flash().attributeExists("success"));
        flushAndClear();

        assertThat(reload().getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(reload().getAppointment()).isEmpty();
        assertThat(reload().getAppointmentChanges()).hasSize(2);
        mvc.perform(get("/banco/requests/" + requestId).with(banco()))
            .andExpect(content().string(containsString("Appuntamento da fissare")))
            .andExpect(content().string(containsString("Storico degli appuntamenti")))
            .andExpect(content().string(containsString("Imprevisto erogatore")));
        mvc.perform(get("/opt/notifications").with(alpha()))
            .andExpect(content().string(containsString("Appuntamento annullato")))
            .andExpect(content().string(containsString("Imprevisto erogatore")));
    }

    /**
     * Review di #250 (#175): l'operatore accetta, poi l'amministratore revoca e anonimizza il suo account, poi il Banco
     * fissa. L'erogatore resta nella pratica ma non ricompare una notifica personale per l'account anonimizzato;
     * l'OPT richiedente la riceve comunque.
     */
    @Test void anonymizedOperatorGetsNoPersonalNotificationWhenTheBancoSchedulesLater() throws Exception {
        var request = reload();
        UUID proposal = request.proposeToProvider(OPERATOR_PROVIDER);
        requests.save(request);
        flushAndClear();
        mvc.perform(post(acceptPath("/operatore", proposal)).with(operator()).with(csrf())).andExpect(status().isFound());
        flushAndClear();
        UUID operatorAccount = accounts.findByRoleInOrderByUsernameAsc(Set.of(Role.OPERATORE_PAGATO_DAL_BANCO)).stream()
            .filter(a -> a.getUsername().equals("operatore-pagato-dal-banco")).findFirst().orElseThrow().getId();
        var admin = user("amministratore-account").roles("AMMINISTRATORE_ACCOUNT");
        mvc.perform(post("/admin/accounts/" + operatorAccount + "/revoke").with(admin).with(csrf()))
            .andExpect(status().isFound()).andExpect(flash().attributeCount(1)).andExpect(flash().attributeExists("revoked"));
        mvc.perform(post("/admin/accounts/" + operatorAccount + "/anonymize").with(admin).with(csrf()))
            .andExpect(status().isFound()).andExpect(flash().attributeCount(1))
            .andExpect(result -> assertThat(result.getFlashMap().containsKey("error")).isFalse());
        flushAndClear();
        assertThat(appointmentPrivacy.exportAccountData(operatorAccount, null).entries()).isEmpty();

        mvc.perform(remote(schedulePath()).with(banco())).andExpect(status().isFound())
            .andExpect(flash().attributeExists("success"));
        flushAndClear();

        assertThat(reload().getAppointment()).isPresent();
        assertThat(appointmentNotifications.findByAccountId(operatorAccount)).isEmpty();
        assertThat(appointmentPrivacy.exportAccountData(operatorAccount, null).entries()).isEmpty();
        assertThat(appointmentNotifications.findByOrganizationId(ALPHA))
            .anySatisfy(n -> assertThat(n.getRequestId()).isEqualTo(requestId));
    }

    @Test void bancoSchedulesForAnOperatorAndTheOperatorIsNotified() throws Exception {
        var request = reload();
        UUID proposal = request.proposeToProvider(OPERATOR_PROVIDER);
        requests.save(request);
        flushAndClear();
        mvc.perform(post(acceptPath("/operatore", proposal)).with(operator()).with(csrf()))
            .andExpect(status().isFound()).andExpect(redirectedUrl("/operatore/proposals"));
        flushAndClear();
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.ACCETTATA);

        mvc.perform(remote(schedulePath()).with(banco())).andExpect(status().isFound());
        flushAndClear();
        assertThat(reload().getAppointment()).map(Appointment::getVideoLink).hasValue("https://meet.example.org/picus");

        String page = mvc.perform(get("/operatore/notifications").with(operator()))
            .andExpect(status().isOk())
            .andExpect(model().attribute("unseenCount", 1L))
            .andExpect(content().string(containsString("A distanza")))
            .andExpect(content().string(containsString("href=\"/operatore/assigned/" + requestId + "\"")))
            .andReturn().getResponse().getContentAsString();
        mvc.perform(get("/operatore").with(operator()))
            .andExpect(content().string(containsString("href=\"/operatore/notifications\"")));
        mvc.perform(get("/opt/notifications").with(alpha()))
            .andExpect(content().string(containsString("href=\"/opt/requests/" + requestId + "\"")));
        // OPT Beta non c'entra: non riceve nulla.
        mvc.perform(get("/opt/notifications").with(beta()))
            .andExpect(content().string(not(containsString(requestId.toString()))));

        String seen = page.substring(page.indexOf("/operatore/notifications/appointments/"));
        seen = seen.substring(0, seen.indexOf('"'));
        mvc.perform(post(seen).with(beta()).with(csrf())).andExpect(status().isForbidden());
        String foreign = seen.replace("/operatore/notifications/", "/opt/notifications/");
        mvc.perform(post(foreign).with(beta()).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post(seen).with(operator()).with(csrf())).andExpect(status().isFound());
        mvc.perform(get("/operatore/notifications").with(operator())).andExpect(model().attribute("unseenCount", 0L));
    }

    @Test void pastDateKeepsTheFormAndSavesNothing() throws Exception {
        acceptedByBeta();
        mvc.perform(post(schedulePath()).with(banco()).with(csrf()).param("date", inDays(-1)).param("time", "10:00")
                .param("mode", "IN_PRESENZA").param("place", "Sede conservata").param("contactPerson", "Referente conservato"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Scegliere una data e un&#39;ora future.")))
            .andExpect(content().string(containsString("value=\"Sede conservata\"")))
            .andExpect(content().string(containsString("id=\"date\"")));
        flushAndClear();
        assertThat(reload().getAppointment()).isEmpty();
    }

    @Test void missingFieldsAreAllShownNextToTheirField() throws Exception {
        acceptedByBeta();
        mvc.perform(post(schedulePath()).with(banco()).with(csrf()).param("mode", "IN_PRESENZA"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("id=\"date-error\"")))
            .andExpect(content().string(containsString("id=\"time-error\"")))
            .andExpect(content().string(containsString("id=\"place-error\"")))
            .andExpect(content().string(containsString("Indicare il referente e un recapito.")))
            .andExpect(content().string(containsString("aria-invalid=\"true\"")));
        mvc.perform(post(schedulePath()).with(banco()).with(csrf()).param("date", inDays(2)).param("time", "9:00 di sera")
                .param("mode", "A_DISTANZA").param("videoLink", "http://non-sicuro.example"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("id=\"time-error\"")));
        mvc.perform(post(schedulePath()).with(banco()).with(csrf()).param("date", inDays(2)).param("time", "09:00")
                .param("mode", "A_DISTANZA").param("videoLink", "http://non-sicuro.example"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("inizia con https://")));
        flushAndClear();
        assertThat(reload().getAppointment()).isEmpty();
    }

    @Test void missingHourOfDaylightSavingIsRejectedNextToTheTime() throws Exception {
        acceptedByBeta();
        // 28 marzo 2027: in Italia le 02:00 diventano le 03:00, quindi le 02:30 non esistono.
        mvc.perform(post(schedulePath()).with(banco()).with(csrf()).param("date", "2027-03-28").param("time", "02:30")
                .param("mode", "IN_PRESENZA").param("place", "Sede").param("contactPerson", "Sportello accoglienza"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("id=\"time-error\"")))
            .andExpect(content().string(containsString("passaggio all&#39;ora legale")));
        flushAndClear();
        assertThat(reload().getAppointment()).isEmpty();
    }

    @Test void fiscalCodesAreRejectedAndNothingIsSaved() throws Exception {
        acceptedByBeta();
        mvc.perform(post(schedulePath()).with(banco()).with(csrf()).param("date", inDays(4)).param("time", "11:00")
                .param("mode", "A_DISTANZA").param("videoLink", "https://meet.example.org/room?assistito=RSSMRA85T10A562S"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("id=\"videoLink-error\"")))
            .andExpect(content().string(containsString("codici fiscali")));
        mvc.perform(post(schedulePath()).with(banco()).with(csrf()).param("date", inDays(4)).param("time", "11:00")
                .param("mode", "IN_PRESENZA").param("place", "Sede").param("contactPerson", "Chiedere di RSSMRA85T10A562S"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("id=\"contactPerson-error\"")));
        flushAndClear();
        assertThat(reload().getAppointment()).isEmpty();
    }

    @Test void onlyTheBancoSchedules() throws Exception {
        acceptedByBeta();
        mvc.perform(get(schedulePath()).with(beta())).andExpect(status().isForbidden());
        mvc.perform(remote(schedulePath()).with(operator())).andExpect(status().isForbidden());
        mvc.perform(get("/banco/requests/" + UUID.randomUUID() + "/appointment").with(banco())).andExpect(status().isNotFound());
        flushAndClear();
        assertThat(reload().getAppointment()).isEmpty();
    }

    @Test void requestNotYetAcceptedCannotBeScheduled() throws Exception {
        propose(OPT_BETA_PROVIDER);
        mvc.perform(get(schedulePath()).with(banco()))
            .andExpect(status().isFound()).andExpect(flash().attribute("error", "La richiesta non è accettata."));
        mvc.perform(remote(schedulePath()).with(banco()))
            .andExpect(status().isFound()).andExpect(flash().attributeExists("error"));
    }

    @Test void bancoMenuCountsAndListsTheRequestsToSchedule() throws Exception {
        acceptedByBeta();
        mvc.perform(get("/banco").with(banco()))
            .andExpect(content().string(containsString("href=\"/banco/appointments\"")))
            .andExpect(content().string(containsString(", 1 da gestire")));
        mvc.perform(get("/banco/appointments").with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Altro da definire")))
            .andExpect(content().string(containsString("Erogatore: OPT Beta")))
            .andExpect(content().string(containsString("href=\"" + schedulePath() + "\"")));
        mvc.perform(remote(schedulePath()).with(banco())).andExpect(status().isFound());
        flushAndClear();
        mvc.perform(get("/banco/appointments").with(banco()))
            .andExpect(content().string(containsString("Nessun appuntamento da fissare.")));
        mvc.perform(get("/banco/appointments").with(beta())).andExpect(status().isForbidden());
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
        mvc.perform(get("/opt/notifications").with(alpha()))
            .andExpect(content().string(containsString("href=\"/opt/requests/" + requestId + "\"")))
            .andExpect(content().string(containsString("Appuntamenti fissati")));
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
}
