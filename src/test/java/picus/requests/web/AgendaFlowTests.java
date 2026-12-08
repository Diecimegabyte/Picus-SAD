package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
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
import picus.requests.application.RequestReference;
import picus.requests.domain.*;

/**
 * US-39: agenda degli appuntamenti di OPT e Operatori pagati dal Banco. Senza le richieste demo, così ogni test
 * vede solo le pratiche che crea; erogatori e account sono quelli demo.
 */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:agenda", "picus.demo.requests=false"})
@AutoConfigureMockMvc
@Transactional
class AgendaFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");
    static final UUID OPT_BETA_PROVIDER = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final UUID CENTRO = UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final ZoneId ROME = ZoneId.of("Europe/Rome");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired EntityManager entityManager;
    UUID measure;

    @BeforeEach void findMeasure() {
        measure = catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id();
    }

    static RequestPostProcessor alpha() { return user("operatore-opt").roles("OPERATORE_OPT"); }
    static RequestPostProcessor beta() { return user("operatore-opt-2").roles("OPERATORE_OPT"); }
    static RequestPostProcessor operator() { return user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO"); }

    static Instant at(int days, int hour, int minute) {
        return LocalDate.now(ROME).plusDays(days).atTime(LocalTime.of(hour, minute)).atZone(ROME).toInstant();
    }

    /** Richiesta dell'organizzazione accettata dall'erogatore; {@code startsAt} nullo = appuntamento da fissare. */
    String accepted(UUID organization, UUID provider, Instant startsAt) {
        var request = new ServiceRequest(organization, measure, RecipientType.NUCLEO, "Nota agenda");
        request.takeCharge();
        UUID proposal = request.proposeToProvider(provider);
        if (startsAt == null) {
            request.recordAcceptance(proposal);
        } else {
            var details = new AppointmentDetails(startsAt, AppointmentMode.IN_PRESENZA, "Sportello accoglienza", "Ufficio servizi", null);
            // Un istante di riferimento precedente permette appuntamenti già passati.
            request.recordAcceptance(proposal, details, UUID.randomUUID(), startsAt.minus(Duration.ofDays(30)));
        }
        var saved = requests.save(request);
        entityManager.flush();
        entityManager.clear();
        return RequestReference.format(requests.findByIdForBanco(saved.getId()).orElseThrow().getNumber());
    }

    String page(RequestPostProcessor user, String path) throws Exception {
        return mvc.perform(get(path).with(user)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test void upcomingComeFirstByTimeGroupedByDayAndPastStayApart() throws Exception {
        String later = accepted(ALPHA, OPT_BETA_PROVIDER, at(5, 10, 0));
        String afternoon = accepted(ALPHA, OPT_BETA_PROVIDER, at(2, 15, 0));
        String morning = accepted(ALPHA, OPT_BETA_PROVIDER, at(2, 9, 0));
        String past = accepted(ALPHA, OPT_BETA_PROVIDER, at(-3, 11, 0));
        String older = accepted(ALPHA, OPT_BETA_PROVIDER, at(-10, 11, 0));

        String upcoming = page(beta(), "/opt/appointments");
        assertThat(upcoming).contains("Prossimi appuntamenti").doesNotContain(past).doesNotContain(older);
        assertThat(upcoming.indexOf(morning)).isPositive().isLessThan(upcoming.indexOf(afternoon));
        assertThat(upcoming.indexOf(afternoon)).isLessThan(upcoming.indexOf(later));
        // Stesso giorno, un solo titolo: le due righe stanno sotto la stessa data.
        assertThat(upcoming).contains("09:00").contains("15:00").contains("10:00");
        assertThat(upcoming.split("class=\"agenda-day\"", -1)).hasSize(3);

        String passati = page(beta(), "/opt/appointments?periodo=passati");
        assertThat(passati).contains("Appuntamenti passati").doesNotContain(morning).doesNotContain(later);
        assertThat(passati.indexOf(past)).as("dal più recente").isPositive().isLessThan(passati.indexOf(older));
    }

    @Test void eachRowShowsMeasureModeOtherPartyAndLeadsToTheDetail() throws Exception {
        String reference = accepted(ALPHA, OPT_BETA_PROVIDER, at(3, 10, 30));
        UUID requestId = requests.findAllForBanco().stream()
            .filter(r -> reference.equals(RequestReference.format(r.getNumber()))).findFirst().orElseThrow().getId();

        mvc.perform(get("/opt/appointments").with(beta()))
            .andExpect(content().string(containsString(reference + " · In presenza")))
            .andExpect(content().string(containsString("Altro da definire")))
            .andExpect(content().string(containsString("OPT richiedente: OPT Alpha")))
            .andExpect(content().string(containsString("Lo eroghi tu")))
            .andExpect(content().string(containsString("href=\"/opt/assigned/" + requestId + "\"")));
        mvc.perform(get("/opt/appointments").with(alpha()))
            .andExpect(content().string(containsString("Erogatore: OPT Beta")))
            .andExpect(content().string(containsString("Richiesto dalla tua OPT")))
            .andExpect(content().string(containsString("href=\"/opt/requests/" + requestId + "\"")));
        mvc.perform(get("/opt/assigned/" + requestId).with(beta()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Sportello accoglienza")))
            .andExpect(content().string(containsString("Ufficio servizi")))
            .andExpect(content().string(containsString("Torna agli appuntamenti")));
    }

    @Test void optFiltersWhatItProvidesFromWhatItRequested() throws Exception {
        String provided = accepted(ALPHA, OPT_BETA_PROVIDER, at(4, 10, 0));
        String requested = accepted(BETA, CENTRO, at(4, 11, 0));

        assertThat(page(beta(), "/opt/appointments")).contains(provided).contains(requested);
        assertThat(page(beta(), "/opt/appointments?vista=erogati")).contains(provided).doesNotContain(requested);
        assertThat(page(beta(), "/opt/appointments?vista=richiesti")).contains(requested).doesNotContain(provided)
            .contains("aria-current=\"page\">Richiesti dalla tua OPT");
        assertThat(page(operator(), "/operatore/appointments")).doesNotContain("Li eroghi tu");
        // L'operatore eroga soltanto: un filtro nell'indirizzo non gli nasconde niente.
        String operatorProvides = accepted(ALPHA, UUID.fromString("77777777-7777-7777-7777-777777777777"), at(4, 12, 0));
        assertThat(page(operator(), "/operatore/appointments?vista=richiesti")).contains(operatorProvides);
    }

    @Test void toScheduleIsOnTopOnlyForWhoMustScheduleIt() throws Exception {
        String toSchedule = accepted(ALPHA, OPT_BETA_PROVIDER, null);
        String scheduled = accepted(ALPHA, OPT_BETA_PROVIDER, at(1, 8, 0));

        String agenda = page(beta(), "/opt/appointments");
        assertThat(agenda.indexOf("Da fissare")).isPositive().isLessThan(agenda.indexOf(toSchedule));
        assertThat(agenda.indexOf(toSchedule)).isLessThan(agenda.indexOf(scheduled));
        assertThat(agenda).contains("lo fissa il Banco").doesNotContain("/appointment\"");
        // L'OPT richiedente non lo fissa: non lo vede tra i «Da fissare».
        assertThat(page(alpha(), "/opt/appointments")).doesNotContain(toSchedule).contains(scheduled);
    }

    @Test void everyoneSeesOnlyTheirOwnAppointments() throws Exception {
        String betaProvides = accepted(ALPHA, OPT_BETA_PROVIDER, at(2, 10, 0));
        String centroProvides = accepted(ALPHA, CENTRO, at(2, 11, 0));
        UUID centroRequest = requests.findAllForBanco().stream()
            .filter(r -> centroProvides.equals(RequestReference.format(r.getNumber()))).findFirst().orElseThrow().getId();

        assertThat(page(beta(), "/opt/appointments")).contains(betaProvides).doesNotContain(centroProvides);
        assertThat(page(operator(), "/operatore/appointments")).doesNotContain(betaProvides).doesNotContain(centroProvides);
        mvc.perform(get("/opt/assigned/" + centroRequest).with(beta())).andExpect(status().isNotFound());
        mvc.perform(get("/operatore/assigned/" + centroRequest).with(operator())).andExpect(status().isNotFound());
    }

    @Test void emptyAgendaSaysSo() throws Exception {
        mvc.perform(get("/operatore/appointments").with(operator()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nessun appuntamento in programma.")));
        mvc.perform(get("/operatore/appointments?periodo=passati").with(operator()))
            .andExpect(content().string(containsString("Nessun appuntamento passato.")));
    }

    @Test void menuHasTheAppointmentsEntry() throws Exception {
        assertThat(page(beta(), "/opt")).contains("href=\"/opt/appointments\"").contains("Appuntamenti");
        assertThat(page(operator(), "/operatore")).contains("href=\"/operatore/appointments\"");
    }
}
