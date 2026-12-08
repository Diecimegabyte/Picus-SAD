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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;
import picus.catalog.api.CatalogQueryService;
import picus.identity.application.AccountAdministrationService;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;
import picus.requests.TestAppointments;
import picus.requests.application.AppointmentNotificationService;
import picus.requests.application.AppointmentService;
import picus.requests.application.OutcomeNotificationService;
import picus.requests.application.RequestsAppointmentPrivacyParticipant;
import picus.requests.domain.AppointmentNotification;
import picus.requests.domain.AppointmentNotificationRepository;
import picus.requests.domain.OutcomeNotification;
import picus.requests.domain.OutcomeNotificationRepository;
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

    @Autowired MockMvc mvc;
    @Autowired TransactionTemplate tx;
    @Autowired EntityManager entityManager;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired AppointmentNotificationRepository notifications;
    @Autowired AppointmentService appointments;
    @Autowired AppointmentNotificationService notificationService;
    @Autowired UserAccountRepository accounts;
    @Autowired OutcomeNotificationRepository outcomes;
    @Autowired OutcomeNotificationService outcomeService;
    @Autowired JdbcTemplate jdbc;
    @Autowired AccountAdministrationService accountAdministration;
    @Autowired ProviderRepository providerRepository;
    @Autowired RequestsAppointmentPrivacyParticipant appointmentPrivacy;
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
        // Il primo operatore fissa e scrive; il secondo, dalla pagina, ha letto la richiesta ancora senza appuntamento
        // e resta fermo sul salvataggio finché il primo non chiude.
        MvcResult loser = firstHoldsWhileSecondWaits("operatore-banco",
            () -> appointments.scheduleForBanco(requestId, TestAppointments.valid()),
            post(schedulePath()).with(user(SECOND_BANCO).roles("OPERATORE_BANCO")).with(csrf())
                .param("date", LocalDate.now(ZoneId.of("Europe/Rome")).plusDays(4).toString()).param("time", "11:00")
                .param("mode", "A_DISTANZA").param("videoLink", "https://meet.example.org/secondo"));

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
        Instant released = secondTabSucceeds(() -> notificationService.markSeen(notificationId),
            post("/opt/notifications/appointments/" + notificationId + "/seen"));
        assertOneConsultationBefore(notificationId, released);
    }

    @Test void markingAllSeenWhileAnotherTabMarksOneKeepsOneConsultation() throws Exception {
        UUID notificationId = scheduled();
        Instant released = secondTabSucceeds(() -> notificationService.markSeen(notificationId),
            post("/opt/notifications/seen"));
        assertOneConsultationBefore(notificationId, released);
    }

    /**
     * Review di #250: una scheda segna come visto un esito mentre l'altra usa «Segna tutte come viste», con esito e
     * appuntamento entrambi nuovi. La conferma in blocco aspetta, poi riesce: un solo «visto» sull'esito e
     * l'appuntamento segnato anche lui.
     */
    @Test void markingAllSeenWhileAnotherTabMarksTheOutcomeSeesBothCategories() throws Exception {
        UUID notificationId = scheduled();
        tx.executeWithoutResult(s -> outcomes.save(OutcomeNotification.forRequest(requests.findByIdForBanco(requestId).orElseThrow())));
        Instant released = secondTabSucceeds(() -> outcomeService.markSeen(requestId), post("/opt/notifications/seen"));

        UUID userId = optAlphaUserId();
        Number outcomeRows = jdbc.queryForObject(
            "select count(*) from request_outcome_seen where request_id = ? and user_id = ?", Number.class, requestId, userId);
        assertThat(outcomeRows.longValue()).isEqualTo(1L);
        tx.executeWithoutResult(s -> assertThat(outcomes.findByRequestIdAndOrganizationId(requestId, ALPHA).orElseThrow()
            .seenAtBy(userId)).hasValueSatisfying(seenAt -> assertThat(seenAt).isBefore(released)));
        assertOneConsultationBefore(notificationId, Instant.now());
    }

    /**
     * Review di #250: il Banco fissa per un operatore mentre l'amministratore lo revoca. Il Banco tiene l'account
     * bloccato, la revoca aspetta e poi riesce; l'anonimizzazione successiva trova la notifica e la cancella.
     */
    @Test void revocationWaitsForTheBancoAndAnonymizationThenRemovesThePersonalNotification() throws Exception {
        UUID operator = acceptedByNewOperator();
        MvcResult revoked = firstHoldsWhileSecondWaits("operatore-banco",
            () -> appointments.scheduleForBanco(requestId, TestAppointments.valid()),
            post("/admin/accounts/" + operator + "/revoke").with(admin()).with(csrf()));
        assertThat(revoked.getFlashMap().containsKey("revoked")).isTrue();
        anonymize(operator);
        assertOnlyTheOptIsNotified(operator);
    }

    /**
     * Review di #250, ordine inverso: la revoca è in corso quando il Banco fissa. Il Banco aspetta la revoca, legge
     * l'account revocato e non crea la notifica personale; l'appuntamento e la notifica dell'OPT ci sono.
     */
    @Test void bancoWaitsForARevocationInProgressAndSkipsThePersonalNotification() throws Exception {
        UUID operator = acceptedByNewOperator();
        MvcResult scheduled = firstHoldsWhileSecondWaits("amministratore-account",
            () -> accountAdministration.revoke(operator),
            post(schedulePath()).with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                .param("date", LocalDate.now(ZoneId.of("Europe/Rome")).plusDays(4).toString()).param("time", "11:00")
                .param("mode", "A_DISTANZA").param("videoLink", "https://meet.example.org/operatore"));
        assertThat(scheduled.getFlashMap().containsKey("success")).isTrue();
        tx.executeWithoutResult(s -> assertThat(notifications.findByAccountId(operator)).isEmpty());
        anonymize(operator);
        assertOnlyTheOptIsNotified(operator);
    }

    /** Operatore nuovo, con il suo profilo erogatore, che ha accettato la richiesta. */
    UUID acceptedByNewOperator() {
        String username = "operatore-revocato-" + UUID.randomUUID().toString().substring(0, 8);
        UUID measure = catalog.activeMeasures().getFirst().id();
        return tx.execute(s -> {
            UUID account = accounts.save(new UserAccount(username, username + "@example.org", "{noop}test",
                Role.OPERATORE_PAGATO_DAL_BANCO, null, false)).getId();
            UUID provider = UUID.randomUUID();
            providerRepository.save(new Provider(provider, "Operatore da revocare", ProviderKind.OPERATORE_PAGATO_DAL_BANCO,
                "Napoli", Set.of(measure), null, account));
            var request = new ServiceRequest(ALPHA, measure, RecipientType.SINGOLO, "Nota della pratica");
            request.takeCharge();
            request.recordAcceptance(request.proposeToProvider(provider));
            requestId = requests.save(request).getId();
            return account;
        });
    }

    void anonymize(UUID account) throws Exception {
        MvcResult result = mvc.perform(post("/admin/accounts/" + account + "/anonymize").with(admin()).with(csrf()))
            .andReturn();
        assertThat(result.getResponse().getStatus()).isEqualTo(302);
        assertThat(result.getFlashMap().containsKey("error")).isFalse();
    }

    void assertOnlyTheOptIsNotified(UUID account) {
        tx.executeWithoutResult(s -> {
            assertThat(requests.findByIdForBanco(requestId).orElseThrow().getAppointment()).isPresent();
            assertThat(notificationsOf(requestId)).singleElement()
                .satisfies(n -> assertThat(n.getOrganizationId()).isEqualTo(ALPHA));
            assertThat(notifications.findByAccountId(account)).isEmpty();
        });
        assertThat(appointmentPrivacy.exportAccountData(account, null).entries()).isEmpty();
    }

    static RequestPostProcessor admin() { return user("amministratore-account").roles("AMMINISTRATORE_ACCOUNT"); }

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
     * L'utente di OPT Alpha segna come vista nella prima scheda, con la transazione aperta; la seconda scheda invia il
     * suo modulo, aspetta la prima e poi riesce (302, non 500).
     *
     * @return quando la prima scheda è stata lasciata chiudere: le consultazioni salvate devono essere precedenti
     */
    Instant secondTabSucceeds(Runnable firstTab, MockHttpServletRequestBuilder secondTab) throws Exception {
        Instant[] released = new Instant[1];
        MvcResult result = firstHoldsWhileSecondWaits("operatore-opt", firstTab,
            secondTab.with(user("operatore-opt").roles("OPERATORE_OPT")).with(csrf()), () -> released[0] = Instant.now());
        assertThat(result.getResponse().getStatus()).isEqualTo(302);
        return released[0];
    }

    MvcResult firstHoldsWhileSecondWaits(String firstUser, Runnable firstAction, MockHttpServletRequestBuilder second)
            throws Exception {
        return firstHoldsWhileSecondWaits(firstUser, firstAction, second, () -> { });
    }

    /**
     * La prima operazione scrive nel database e tiene aperta la transazione. La seconda arriva dalla pagina; si
     * rilascia la prima solo quando H2 dice che una sessione è bloccata da un'altra, cioè quando la seconda è ferma
     * sul punto di contesa. Così il test non può diventare un'esecuzione in sequenza.
     */
    MvcResult firstHoldsWhileSecondWaits(String firstUser, Runnable firstAction, MockHttpServletRequestBuilder second,
                                         Runnable beforeRelease) throws Exception {
        var firstHolds = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        CompletableFuture<Void> first = CompletableFuture.runAsync(() -> as(firstUser, () -> tx.execute(s -> {
            firstAction.run();
            entityManager.flush();
            firstHolds.countDown();
            await(release);
            return null;
        })));
        // Se la prima operazione fallisce prima di fermarsi, il test mostra il suo errore invece di aspettare.
        CompletableFuture.anyOf(first, CompletableFuture.runAsync(() -> await(firstHolds))).get(30, TimeUnit.SECONDS);
        if (first.isCompletedExceptionally()) {
            first.join();
        }
        assertThat(blockedSessions()).isZero();
        CompletableFuture<MvcResult> secondDone = CompletableFuture.supplyAsync(() -> perform(second));
        awaitBlockedSession(secondDone);
        assertThat(secondDone).as("la seconda operazione aspetta la prima").isNotDone();
        beforeRelease.run();
        release.countDown();
        first.get(30, TimeUnit.SECONDS);
        return secondDone.get(30, TimeUnit.SECONDS);
    }

    long blockedSessions() {
        return jdbc.queryForObject("select count(*) from information_schema.sessions where blocker_id is not null",
            Long.class);
    }

    void awaitBlockedSession(CompletableFuture<?> second) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (blockedSessions() == 0) {
            assertThat(second).as("la seconda operazione è finita senza aspettare la prima").isNotDone();
            assertThat(System.nanoTime()).as("nessuna sessione bloccata entro 20 secondi").isLessThan(deadline);
            Thread.sleep(10);
        }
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

    /** Il caso d'uso legge l'account dal contesto di sicurezza del thread; il ruolo serve ai servizi protetti. */
    <T> T as(String username, Supplier<T> action) {
        var role = accounts.findByUsernameOrEmail(username).orElseThrow().getRole();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(username, null,
            List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
        SecurityContextHolder.setContext(context);
        try {
            return action.get();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
