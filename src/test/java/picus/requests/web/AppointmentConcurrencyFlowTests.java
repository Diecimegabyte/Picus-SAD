package picus.requests.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import picus.catalog.api.CatalogQueryService;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.requests.TestAppointments;
import picus.requests.application.AppointmentNotificationService;
import picus.requests.application.AppointmentService;
import picus.requests.domain.AppointmentNotification;
import picus.requests.domain.AppointmentNotificationRepository;
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/**
 * US-42 con transazioni vere e separate (criterio 9 e review di #250). Un'operazione resta a metà, con la sua
 * transazione aperta, mentre l'altra arriva dalla pagina: così l'ordine è deterministico.
 *
 * <ul>
 *   <li>Due operatori del Banco fissano insieme: un solo appuntamento, una notifica per destinatario, e chi arriva
 *       secondo torna al dettaglio con un messaggio invece di un errore.</li>
 *   <li>Lo stesso utente segna come vista la stessa notifica da due schede: una sola consultazione, nessun 500.</li>
 * </ul>
 */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:appointment-concurrency;LOCK_TIMEOUT=10000",
    "picus.demo.offered-measures=true", "picus.demo.requests=false"})
@AutoConfigureMockMvc
class AppointmentConcurrencyFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OPT_BETA_PROVIDER = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final String SECOND_BANCO = "operatore-banco-concorrenza";
    static final long PAUSE_MS = 1_000;

    @Autowired MockMvc mvc;
    @Autowired TransactionTemplate tx;
    @Autowired EntityManager entityManager;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired AppointmentNotificationRepository notifications;
    @Autowired AppointmentService appointments;
    @Autowired AppointmentNotificationService notificationService;
    @Autowired UserAccountRepository accounts;
    UUID requestId;

    @BeforeEach void acceptedRequestWithoutAppointment() {
        if (accounts.findByRoleInOrderByUsernameAsc(Set.of(Role.OPERATORE_BANCO)).stream()
                .noneMatch(a -> a.getUsername().equals(SECOND_BANCO))) {
            accounts.save(new UserAccount(SECOND_BANCO, SECOND_BANCO + "@example.org", "{noop}test",
                Role.OPERATORE_BANCO, null, false));
        }
        UUID measure = catalog.activeMeasures().getFirst().id();
        requestId = tx.execute(status -> {
            var request = new ServiceRequest(ALPHA, measure, RecipientType.SINGOLO, "Nota della pratica");
            request.takeCharge();
            request.recordAcceptance(request.proposeToProvider(OPT_BETA_PROVIDER));
            return requests.save(request).getId();
        });
    }

    @Test void secondBancoOperatorGetsAMessageAndOnlyOneAppointmentWithItsNotificationsRemains() throws Exception {
        var firstHolds = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        // Primo operatore: fissa e scrive nel database, ma non chiude la transazione finché non glielo si dice.
        CompletableFuture<Void> first = CompletableFuture.runAsync(() -> as("operatore-banco", () -> tx.execute(s -> {
            appointments.scheduleForBanco(requestId, TestAppointments.valid());
            entityManager.flush();
            firstHolds.countDown();
            await(release);
            return null;
        })));
        await(firstHolds);
        // Secondo operatore, dalla pagina: legge la richiesta ancora senza appuntamento e si ferma sul salvataggio.
        CompletableFuture<MvcResult> second = CompletableFuture.supplyAsync(() -> perform(post(schedulePath())
            .with(user(SECOND_BANCO).roles("OPERATORE_BANCO")).with(csrf())
            .param("date", LocalDate.now(ZoneId.of("Europe/Rome")).plusDays(4).toString()).param("time", "11:00")
            .param("mode", "A_DISTANZA").param("videoLink", "https://meet.example.org/secondo")));
        Thread.sleep(PAUSE_MS);
        release.countDown();
        first.get(30, TimeUnit.SECONDS);
        MvcResult loser = second.get(30, TimeUnit.SECONDS);

        assertThat(loser.getResponse().getStatus()).isEqualTo(302);
        assertThat(loser.getResponse().getRedirectedUrl()).isEqualTo("/banco/requests/" + requestId);
        assertThat(loser.getFlashMap().get("error"))
            .isEqualTo("L'appuntamento di questa richiesta è già fissato. Aggiornare la pagina.");
        tx.executeWithoutResult(s -> {
            Number stored = (Number) entityManager.createNativeQuery(
                    "select count(*) from request_appointments where request_id = ?1")
                .setParameter(1, requestId).getSingleResult();
            assertThat(stored.longValue()).isEqualTo(1L);
            assertThat(requests.findByIdForBanco(requestId).orElseThrow().getAppointment().orElseThrow().getVideoLink())
                .isNotEqualTo("https://meet.example.org/secondo");
            List<AppointmentNotification> sent = notificationsOf(requestId);
            assertThat(sent).hasSize(2);
            assertThat(sent).extracting(AppointmentNotification::getAudience)
                .containsExactlyInAnyOrder(AppointmentNotification.Audience.RICHIEDENTE,
                    AppointmentNotification.Audience.EROGATORE);
        });
    }

    @Test void markingTheSameNotificationSeenFromTwoTabsKeepsOneConsultation() throws Exception {
        UUID notificationId = scheduled();
        holdWhileSecondTabPosts(notificationId, post("/opt/notifications/appointments/" + notificationId + "/seen"));
    }

    @Test void markingAllSeenWhileAnotherTabMarksOneKeepsOneConsultation() throws Exception {
        UUID notificationId = scheduled();
        holdWhileSecondTabPosts(notificationId, post("/opt/notifications/seen"));
    }

    /** Il Banco fissa; restituisce la notifica dell'OPT richiedente (OPT Alpha). */
    UUID scheduled() {
        as("operatore-banco", () -> {
            appointments.scheduleForBanco(requestId, TestAppointments.valid());
            return null;
        });
        return tx.execute(s -> notificationsOf(requestId).stream()
            .filter(n -> ALPHA.equals(n.getOrganizationId())).findFirst().orElseThrow().getId());
    }

    /**
     * L'utente di OPT Alpha segna come vista in una transazione che resta aperta; intanto la seconda scheda invia
     * il suo modulo. La seconda deve aspettare e poi riuscire, lasciando una sola consultazione: quella della prima,
     * salvata prima di lasciarla proseguire.
     */
    void holdWhileSecondTabPosts(UUID notificationId, MockHttpServletRequestBuilder secondTab) throws Exception {
        var firstHolds = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        CompletableFuture<Void> first = CompletableFuture.runAsync(() -> as("operatore-opt", () -> tx.execute(s -> {
            notificationService.markSeen(notificationId);
            entityManager.flush();
            firstHolds.countDown();
            await(release);
            return null;
        })));
        await(firstHolds);
        CompletableFuture<MvcResult> second = CompletableFuture.supplyAsync(() -> perform(secondTab
            .with(user("operatore-opt").roles("OPERATORE_OPT")).with(csrf())));
        Thread.sleep(PAUSE_MS);
        assertThat(second).as("la seconda scheda aspetta la prima").isNotDone();
        Instant released = Instant.now();
        release.countDown();
        first.get(30, TimeUnit.SECONDS);
        MvcResult result = second.get(30, TimeUnit.SECONDS);
        assertThat(result.getResponse().getStatus()).isEqualTo(302);
        assertOneConsultationBefore(notificationId, released);
    }

    void assertOneConsultationBefore(UUID notificationId, Instant released) {
        UUID userId = optAlphaUserId();
        tx.executeWithoutResult(s -> {
            Number rows = (Number) entityManager.createNativeQuery("select count(*) from request_appointment_notification_seen"
                    + " where notification_id = ?1 and user_id = ?2")
                .setParameter(1, notificationId).setParameter(2, userId).getSingleResult();
            assertThat(rows.longValue()).isEqualTo(1L);
            AppointmentNotification stored = notifications.findByOrganizationId(ALPHA).stream()
                .filter(n -> n.getId().equals(notificationId)).findFirst().orElseThrow();
            assertThat(stored.seenAtBy(userId)).hasValueSatisfying(seenAt -> assertThat(seenAt).isBefore(released));
        });
    }

    UUID optAlphaUserId() {
        return accounts.findByRoleInOrderByUsernameAsc(Set.of(Role.OPERATORE_OPT)).stream()
            .filter(a -> a.getUsername().equals("operatore-opt")).findFirst().orElseThrow().getId();
    }

    List<AppointmentNotification> notificationsOf(UUID request) {
        return entityManager.createQuery("select n from AppointmentNotification n where n.requestId = :id",
                AppointmentNotification.class).setParameter("id", request).getResultList();
    }

    String schedulePath() { return "/banco/requests/" + requestId + "/appointment"; }

    MvcResult perform(MockHttpServletRequestBuilder request) {
        try {
            return mvc.perform(request).andReturn();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(30, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** Il caso d'uso legge l'account dal contesto di sicurezza del thread, come fanno i dati demo. */
    static <T> T as(String username, Supplier<T> action) {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(username, null, List.of()));
        SecurityContextHolder.setContext(context);
        try {
            return action.get();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
