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
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.application.AppointmentService;
import picus.requests.application.RequestReference;
import picus.requests.domain.*;

/**
 * US-41: registrazione dell'esito dell'appuntamento (Svolto / Non svolto con motivo incluso Altro) dopo
 * l'orario previsto, lato erogatore (o Banco per il Centro PICUS), visibilità per OPT richiedente e Banco, ritorno a
 * «Appuntamento da fissare» su Non svolto e notifica all'OPT richiedente solo su Svolto.
 */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:appointment-outcome", "picus.demo.offered-measures=true",
    "picus.demo.requests=false"})
@AutoConfigureMockMvc
@Transactional
class AppointmentOutcomeFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OPT_BETA_PROVIDER = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final UUID CENTRO = UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final UUID OPERATOR_PROVIDER = UUID.fromString("77777777-7777-7777-7777-777777777777");
    static final ZoneId ROME = ZoneId.of("Europe/Rome");

    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired AppointmentNotificationRepository appointmentNotifications;
    @Autowired AppointmentService appointmentService;
    @Autowired EntityManager entityManager;

    UUID measure;

    @BeforeEach void findMeasure() {
        measure = catalog.activeMeasures().stream()
            .filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id();
    }

    static RequestPostProcessor alpha() { return user("operatore-opt").roles("OPERATORE_OPT"); }
    static RequestPostProcessor beta() { return user("operatore-opt-2").roles("OPERATORE_OPT"); }
    static RequestPostProcessor banco() { return user("operatore-banco").roles("OPERATORE_BANCO"); }
    static RequestPostProcessor operator() { return user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO"); }

    void flushAndClear() { entityManager.flush(); entityManager.clear(); }

    long countToScheduleAsBanco() {
        var auth = new UsernamePasswordAuthenticationToken(
            "operatore-banco", "N/A", List.of(new SimpleGrantedAuthority("ROLE_OPERATORE_BANCO")));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContext previous = SecurityContextHolder.getContext();
        try {
            SecurityContextHolder.setContext(context);
            return appointmentService.countToScheduleForBanco();
        } finally {
            SecurityContextHolder.setContext(previous);
        }
    }

    static Instant at(int days, int hour, int minute) {
        return LocalDate.now(ROME).plusDays(days).atTime(LocalTime.of(hour, minute)).atZone(ROME).toInstant();
    }

    /** Crea una richiesta di {@code requesterOrg} accettata da {@code provider} con appuntamento all'istante dato. */
    UUID createAcceptedWithAppointment(UUID requesterOrg, UUID provider, Instant startsAt) {
        var request = new ServiceRequest(requesterOrg, measure, RecipientType.NUCLEO, "Nota della pratica");
        request.takeCharge();
        UUID proposal = request.proposeToProvider(provider);
        var details = new AppointmentDetails(startsAt, AppointmentMode.IN_PRESENZA,
            "Sportello accoglienza", "Operatore accoglienza", null);
        request.recordAcceptance(proposal, details, UUID.randomUUID(), startsAt.minus(Duration.ofDays(10)));
        UUID id = requests.save(request).getId();
        flushAndClear();
        return id;
    }

    ServiceRequest reload(UUID id) { return requests.findByIdForBanco(id).orElseThrow(); }

    String currentAppointmentId(UUID id) { return reload(id).getAppointment().orElseThrow().getId().toString(); }

    @Test void providerCannotRecordOutcomeBeforeAppointmentTime() throws Exception {
        UUID id = createAcceptedWithAppointment(ALPHA, OPT_BETA_PROVIDER, at(2, 10, 0));
        String appointmentId = currentAppointmentId(id);

        mvc.perform(get("/opt/assigned/" + id).with(beta()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("L'esito potrà essere registrato dopo l'orario dell'appuntamento.")))
            .andExpect(content().string(not(containsString("/outcome\""))));

        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(beta()).with(csrf())
                .param("appointmentId", appointmentId)
                .param("outcome", "SVOLTO"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/opt/assigned/" + id))
            .andExpect(flash().attributeExists("error"));
        flushAndClear();

        assertThat(reload(id).getAppointment()).hasValueSatisfying(a -> assertThat(a.hasOutcome()).isFalse());
        assertThat(appointmentNotifications.findByOrganizationId(ALPHA)).isEmpty();
    }

    @Test void pastAppointmentWithoutOutcomeShowsToRecordInAgendaAndSvoltoNotifiesOnlyRequester() throws Exception {
        UUID id = createAcceptedWithAppointment(ALPHA, OPT_BETA_PROVIDER, at(-2, 10, 0));
        String reference = RequestReference.format(reload(id).getNumber());
        String appointmentId = currentAppointmentId(id);

        mvc.perform(get("/opt/appointments?periodo=passati").with(beta()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString(reference)))
            .andExpect(content().string(containsString("Esito da registrare")));
        // L'OPT richiedente non registra l'esito: non vede «Esito da registrare» nella propria agenda.
        mvc.perform(get("/opt/appointments?periodo=passati").with(alpha()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString(reference)))
            .andExpect(content().string(not(containsString("Esito da registrare"))));

        mvc.perform(get("/opt/assigned/" + id).with(beta()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Registra esito appuntamento")))
            .andExpect(content().string(containsString("name=\"appointmentId\" value=\"" + appointmentId + "\"")))
            .andExpect(content().string(containsString("/js/esito-appuntamento-form.js")));

        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(beta()).with(csrf())
                .param("appointmentId", appointmentId)
                .param("outcome", "SVOLTO"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/opt/assigned/" + id))
            .andExpect(flash().attribute("success", containsString("appuntamento svolto")));
        flushAndClear();

        var stored = reload(id);
        assertThat(stored.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(stored.getAppointment()).hasValueSatisfying(a -> assertThat(a.isHeld()).isTrue());

        // Solo l'OPT richiedente riceve la notifica «Appuntamento svolto»; l'erogatore no.
        List<AppointmentNotification> alphaNotices = appointmentNotifications.findByOrganizationId(ALPHA);
        assertThat(alphaNotices).singleElement().satisfies(n -> {
            assertThat(n.getKind()).isEqualTo(AppointmentNotification.Kind.SVOLTO);
            assertThat(n.getRequestId()).isEqualTo(id);
        });
        assertThat(appointmentNotifications.findByOrganizationId(UUID.fromString("22222222-2222-2222-2222-222222222222")))
            .isEmpty();

        mvc.perform(get("/opt/notifications").with(alpha()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Appuntamento svolto")))
            .andExpect(content().string(containsString("href=\"/opt/requests/" + id + "\"")))
            .andExpect(model().attribute("unseenCount", 1L));

        mvc.perform(get("/opt/requests/" + id).with(alpha()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Svolto")))
            .andExpect(content().string(containsString("Prestazione svolta")));
        mvc.perform(get("/banco/requests/" + id).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Svolto")));

        mvc.perform(get("/opt/appointments?periodo=passati").with(beta()))
            .andExpect(content().string(containsString("Svolto")))
            .andExpect(content().string(not(containsString("Esito da registrare"))));
        assertThat(countToScheduleAsBanco()).isZero();
    }

    @Test void operatorRecordsOutcomeOnAssignedRoute() throws Exception {
        UUID id = createAcceptedWithAppointment(ALPHA, OPERATOR_PROVIDER, at(-1, 14, 0));
        String appointmentId = currentAppointmentId(id);

        mvc.perform(get("/operatore/appointments?periodo=passati").with(operator()))
            .andExpect(content().string(containsString("Esito da registrare")));

        mvc.perform(post("/operatore/assigned/" + id + "/outcome").with(operator()).with(csrf())
                .param("appointmentId", appointmentId)
                .param("outcome", "SVOLTO"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/operatore/assigned/" + id));
        flushAndClear();

        assertThat(reload(id).getAppointment()).hasValueSatisfying(a -> assertThat(a.isHeld()).isTrue());
        assertThat(appointmentNotifications.findByOrganizationId(ALPHA)).singleElement()
            .satisfies(n -> assertThat(n.getKind()).isEqualTo(AppointmentNotification.Kind.SVOLTO));
    }

    @Test void notHeldReturnsToScheduleWithoutNotifyingRequesterAndSupportsMultipleRetries() throws Exception {
        UUID id = createAcceptedWithAppointment(ALPHA, OPT_BETA_PROVIDER, at(-5, 9, 30));
        String reference = RequestReference.format(reload(id).getNumber());
        String firstAppointmentId = currentAppointmentId(id);

        // Primo appuntamento: Non svolto (Persona non presentata).
        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(beta()).with(csrf())
                .param("appointmentId", firstAppointmentId)
                .param("outcome", "NON_SVOLTO")
                .param("notHeldReason", "PERSONA_NON_PRESENTATA"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/opt/assigned/" + id));
        flushAndClear();

        var afterFirst = reload(id);
        assertThat(afterFirst.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(afterFirst.getAppointment()).isEmpty();
        assertThat(afterFirst.getNotHeldAppointments()).singleElement().satisfies(a ->
            assertThat(a.getNotHeldReason()).isEqualTo(AppointmentNotHeldReason.PERSONA_NON_PRESENTATA));
        // Nessuna notifica all'OPT richiedente in caso di Non svolto.
        assertThat(appointmentNotifications.findByOrganizationId(ALPHA)).isEmpty();

        // Torna tra gli appuntamenti da fissare per il Banco e in «Da fissare» nell'agenda erogatore.
        assertThat(countToScheduleAsBanco()).isEqualTo(1L);
        mvc.perform(get("/banco/appointments").with(banco()))
            .andExpect(content().string(containsString(reference)));
        mvc.perform(get("/opt/appointments").with(beta()))
            .andExpect(content().string(containsString("Da fissare")))
            .andExpect(content().string(containsString(reference)));
        mvc.perform(get("/opt/appointments?periodo=passati").with(beta()))
            .andExpect(content().string(containsString("Non svolto")))
            .andExpect(content().string(containsString("Persona non presentata")));

        // L'OPT richiedente vede stato e primo appuntamento fallito nella pagina della richiesta.
        mvc.perform(get("/opt/requests/" + id).with(alpha()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Da fissare")))
            .andExpect(content().string(containsString("L'appuntamento precedente non si è svolto")))
            .andExpect(content().string(containsString("Appuntamenti precedenti non svolti")))
            .andExpect(content().string(containsString("Persona non presentata")));

        // Il Banco fissa un secondo appuntamento (US-42).
        String secondDay = LocalDate.now(ROME).plusDays(4).toString();
        mvc.perform(post("/banco/requests/" + id + "/appointment").with(banco()).with(csrf())
                .param("date", secondDay).param("time", "11:15").param("mode", "A_DISTANZA")
                .param("videoLink", "https://meet.example.org/secondo"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/banco/requests/" + id));
        flushAndClear();

        assertThat(countToScheduleAsBanco()).isZero();
        var afterSecondSchedule = reload(id);
        assertThat(afterSecondSchedule.getAppointment()).hasValueSatisfying(a -> {
            assertThat(a.getVideoLink()).isEqualTo("https://meet.example.org/secondo");
            assertThat(a.hasOutcome()).isFalse();
        });
        // Simula il trascorrere del tempo del secondo appuntamento per registrare un secondo Non svolto («Altro»).
        Appointment second = afterSecondSchedule.getAppointment().orElseThrow();
        entityManager.createNativeQuery("update request_appointments set starts_at = ?1 where id = ?2")
            .setParameter(1, at(-1, 11, 15)).setParameter(2, second.getId()).executeUpdate();
        flushAndClear();

        // Un invio stantio con l'ID del primo appuntamento viene respinto senza toccare il secondo.
        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(beta()).with(csrf())
                .param("appointmentId", firstAppointmentId)
                .param("outcome", "SVOLTO"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/opt/assigned/" + id))
            .andExpect(flash().attributeExists("error"));
        flushAndClear();
        assertThat(reload(id).getAppointment()).hasValueSatisfying(a -> assertThat(a.hasOutcome()).isFalse());

        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(beta()).with(csrf())
                .param("appointmentId", second.getId().toString())
                .param("outcome", "NON_SVOLTO")
                .param("notHeldReason", "ALTRO"))
            .andExpect(status().isFound());
        flushAndClear();

        // Terzo appuntamento fissato e poi svolto: l'OPT richiedente vede Svolto + storico dei due falliti.
        String thirdDay = LocalDate.now(ROME).plusDays(6).toString();
        mvc.perform(post("/banco/requests/" + id + "/appointment").with(banco()).with(csrf())
                .param("date", thirdDay).param("time", "16:00").param("mode", "A_DISTANZA")
                .param("videoLink", "https://meet.example.org/terzo"))
            .andExpect(status().isFound());
        flushAndClear();

        Appointment third = reload(id).getAppointment().orElseThrow();
        entityManager.createNativeQuery("update request_appointments set starts_at = ?1 where id = ?2")
            .setParameter(1, Instant.now().minus(Duration.ofHours(1))).setParameter(2, third.getId()).executeUpdate();
        flushAndClear();

        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(beta()).with(csrf())
                .param("appointmentId", third.getId().toString())
                .param("outcome", "SVOLTO"))
            .andExpect(status().isFound());
        flushAndClear();

        mvc.perform(get("/opt/requests/" + id).with(alpha()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Prestazione svolta")))
            .andExpect(content().string(containsString("https://meet.example.org/terzo")))
            .andExpect(content().string(containsString("Appuntamenti precedenti non svolti")))
            .andExpect(content().string(containsString("Motivo: Altro")))
            .andExpect(content().string(containsString("Motivo: Persona non presentata")));
        assertThat(appointmentNotifications.findByOrganizationId(ALPHA))
            .filteredOn(n -> n.getKind() == AppointmentNotification.Kind.SVOLTO)
            .hasSize(1);
    }

    @Test void nonSvoltoRequiresReasonAndAltroIsAcceptedWithoutFreeText() throws Exception {
        UUID id = createAcceptedWithAppointment(ALPHA, OPT_BETA_PROVIDER, at(-1, 10, 0));
        String appointmentId = currentAppointmentId(id);

        // Non svolto senza motivo -> errore accanto al campo e nulla salvato.
        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(beta()).with(csrf())
                .param("appointmentId", appointmentId)
                .param("outcome", "NON_SVOLTO"))
            .andExpect(status().isOk())
            .andExpect(model().attributeHasFieldErrors("outcomeForm", "notHeldReason"));
        flushAndClear();
        assertThat(reload(id).getAppointment()).hasValueSatisfying(a -> assertThat(a.hasOutcome()).isFalse());

        // Altro viene accettato direttamente senza campo di testo libero (US-41, criterio 2).
        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(beta()).with(csrf())
                .param("appointmentId", appointmentId)
                .param("outcome", "NON_SVOLTO")
                .param("notHeldReason", "ALTRO"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/opt/assigned/" + id));
        flushAndClear();

        assertThat(reload(id).getAppointment()).isEmpty();
        assertThat(reload(id).getNotHeldAppointments()).singleElement().satisfies(a ->
            assertThat(a.getNotHeldReason()).isEqualTo(AppointmentNotHeldReason.ALTRO));
    }

    @Test void missingOrUnknownAppointmentIdIsRejectedWithoutChangingState() throws Exception {
        UUID id = createAcceptedWithAppointment(ALPHA, OPT_BETA_PROVIDER, at(-1, 10, 0));

        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(beta()).with(csrf())
                .param("outcome", "SVOLTO"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/opt/assigned/" + id))
            .andExpect(flash().attributeExists("error"));

        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(beta()).with(csrf())
                .param("appointmentId", UUID.randomUUID().toString())
                .param("outcome", "SVOLTO"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/opt/assigned/" + id))
            .andExpect(flash().attributeExists("error"));
        flushAndClear();

        assertThat(reload(id).getAppointment()).hasValueSatisfying(a -> assertThat(a.hasOutcome()).isFalse());
    }

    @Test void centroPicusOutcomeIsRecordedByBancoOnlyAfterTimeAndNotForOtherProviders() throws Exception {
        UUID centroFuture = createAcceptedWithAppointment(ALPHA, CENTRO, at(2, 10, 0));
        String futureApptId = currentAppointmentId(centroFuture);
        mvc.perform(get("/banco/requests/" + centroFuture).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("/appointment/outcome"))));
        mvc.perform(post("/banco/requests/" + centroFuture + "/appointment/outcome").with(banco()).with(csrf())
                .param("appointmentId", futureApptId)
                .param("outcome", "SVOLTO"))
            .andExpect(status().isFound())
            .andExpect(flash().attributeExists("error"));

        UUID centroPast = createAcceptedWithAppointment(ALPHA, CENTRO, at(-1, 10, 0));
        String pastApptId = currentAppointmentId(centroPast);
        mvc.perform(get("/banco/requests/" + centroPast).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Registra esito appuntamento")))
            .andExpect(content().string(containsString("name=\"appointmentId\" value=\"" + pastApptId + "\"")));
        mvc.perform(post("/banco/requests/" + centroPast + "/appointment/outcome").with(banco()).with(csrf())
                .param("appointmentId", pastApptId)
                .param("outcome", "NON_SVOLTO")
                .param("notHeldReason", "EROGATORE_NON_DISPONIBILE"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/banco/requests/" + centroPast))
            .andExpect(flash().attributeExists("success"));
        flushAndClear();
        assertThat(reload(centroPast).getAppointment()).isEmpty();
        assertThat(reload(centroPast).getNotHeldAppointments()).hasSize(1);

        // Il Banco NON può registrare l'esito per un erogatore con account (OPT Beta).
        UUID betaPast = createAcceptedWithAppointment(ALPHA, OPT_BETA_PROVIDER, at(-1, 10, 0));
        String betaApptId = currentAppointmentId(betaPast);
        mvc.perform(get("/banco/requests/" + betaPast).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("/appointment/outcome"))))
            .andExpect(content().string(containsString("viene registrato dall'erogatore")));
        mvc.perform(post("/banco/requests/" + betaPast + "/appointment/outcome").with(banco()).with(csrf())
                .param("appointmentId", betaApptId)
                .param("outcome", "SVOLTO"))
            .andExpect(status().isFound())
            .andExpect(flash().attributeExists("error"));
        flushAndClear();
        assertThat(reload(betaPast).getAppointment()).hasValueSatisfying(a -> assertThat(a.hasOutcome()).isFalse());
    }

    @Test void strangerGetsNotFoundEvenWithInvalidPayload() throws Exception {
        UUID id = createAcceptedWithAppointment(ALPHA, OPT_BETA_PROVIDER, at(-1, 10, 0));
        UUID centroId = createAcceptedWithAppointment(ALPHA, CENTRO, at(-1, 10, 0));
        String appointmentId = currentAppointmentId(id);
        String centroAppointmentId = currentAppointmentId(centroId);

        // OPT Alpha (richiedente, non erogatrice) e Operatore ottengono 404.
        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(alpha()).with(csrf())
                .param("appointmentId", appointmentId)
                .param("outcome", "SVOLTO"))
            .andExpect(status().isNotFound());
        mvc.perform(post("/opt/assigned/" + id + "/outcome").with(alpha()).with(csrf()))
            .andExpect(status().isNotFound());
        mvc.perform(post("/operatore/assigned/" + id + "/outcome").with(operator()).with(csrf())
                .param("appointmentId", appointmentId)
                .param("outcome", "SVOLTO"))
            .andExpect(status().isNotFound());
        mvc.perform(post("/opt/assigned/" + centroId + "/outcome").with(beta()).with(csrf())
                .param("appointmentId", centroAppointmentId)
                .param("outcome", "SVOLTO"))
            .andExpect(status().isNotFound());
        flushAndClear();

        assertThat(reload(id).getAppointment()).hasValueSatisfying(a -> assertThat(a.hasOutcome()).isFalse());
        assertThat(reload(centroId).getAppointment()).hasValueSatisfying(a -> assertThat(a.hasOutcome()).isFalse());
    }
}