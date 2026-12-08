package picus.privacy.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import picus.identity.api.UserRole;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.CommunicationRepository;
import picus.communications.domain.RecipientKind;
import picus.communications.domain.RecipientGroupType;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;
import picus.reporting.application.QuarterlySummaryView;
import picus.reporting.domain.OperatorContractLevel;
import picus.reporting.domain.OperatorContractType;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.ServiceNetworkNode;
import picus.requests.TestAppointments;
import picus.requests.domain.AppointmentNotification;
import picus.requests.domain.AppointmentNotificationRepository;
import picus.requests.domain.OutcomeNotification;
import picus.requests.domain.OutcomeNotificationRepository;
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:data-retention-job",
        "picus.retention.quarterly-sheets=730d",
        "picus.retention.section-one=730d",
        "picus.retention.communications=730d",
        "picus.retention.requests=730d",
        "picus.retention.revoked-accounts=730d",
        "picus.retention.audit-events=365d",
        "picus.retention.enabled=true"
})
@AutoConfigureMockMvc
class DataRetentionJobIntegrationTest {

    @Autowired
    private DataRetentionJob job;

    @Autowired
    private CommunicationRepository communications;

    @Autowired
    private CommunicationRecipientRepository recipients;

    @Autowired
    private UserAccountRepository accounts;

    @Autowired
    private ProviderRepository providers;

    @Autowired
    private ServiceRequestRepository requests;

    @Autowired
    private AppointmentNotificationRepository appointmentNotifications;

    @Autowired
    private OutcomeNotificationRepository outcomeNotifications;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private OperatorQuarterlySheetRepository quarterlySheets;

    @Autowired
    private MockMvc mvc;

    @Test
    void scheduledRunCommitsRetentionAndPreservesFutureAppointmentsAndQuarterlyTotals() throws Exception {
        Instant now = Instant.now();

        UserAccount oldAccount = new UserAccount(
                "account-v-vecchio-" + UUID.randomUUID(),
                "vecchio@example.test",
                "{noop}hash",
                Role.OPERATORE_PAGATO_DAL_BANCO,
                null,
                false);
        oldAccount.recordCreation("sistema", now.minus(1000, ChronoUnit.DAYS));
        oldAccount.revoke("sistema", now.minus(800, ChronoUnit.DAYS));
        accounts.save(oldAccount);

        UserAccount recentAccount = new UserAccount(
                "account-v-recente-" + UUID.randomUUID(),
                "recente@example.test",
                "{noop}hash",
                Role.OPERATORE_PAGATO_DAL_BANCO,
                null,
                false);
        recentAccount.recordCreation("sistema", now.minus(100, ChronoUnit.DAYS));
        recentAccount.revoke("sistema", now.minus(100, ChronoUnit.DAYS));
        accounts.save(recentAccount);

        UUID providerId = UUID.randomUUID();
        new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                providers.save(new Provider(providerId, "Nome personale da rimuovere",
                        ProviderKind.OPERATORE_PAGATO_DAL_BANCO, "Napoli", Set.of(), null, oldAccount.getId())));

        ReportingQuarter quarter = ReportingQuarter.current();
        OperatorQuarterlySheet expiredSheet = submittedSheet(oldAccount.getId(), quarter, now.minus(900, ChronoUnit.DAYS), now.minus(800, ChronoUnit.DAYS), "Cognome Scaduto");
        OperatorQuarterlySheet pendingMinisterSheet = submittedSheet(
                UUID.randomUUID(), quarter, now.minus(900, ChronoUnit.DAYS), null, "Cognome In Attesa");
        OperatorQuarterlySheet recentSheet = submittedSheet(
                UUID.randomUUID(), quarter, now.minus(50, ChronoUnit.DAYS), now.minus(40, ChronoUnit.DAYS), "Cognome Recente");
        OperatorQuarterlySheet recentSheetForRevokedAccount = submittedSheet(
                oldAccount.getId(), quarter.previous(), now.minus(50, ChronoUnit.DAYS),
                now.minus(40, ChronoUnit.DAYS), "Cognome Da Conservare");
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            quarterlySheets.save(expiredSheet);
            quarterlySheets.save(pendingMinisterSheet);
            quarterlySheets.save(recentSheet);
            quarterlySheets.save(recentSheetForRevokedAccount);
        });
        QuarterlySummaryView summaryBefore = summary(quarter);

        UUID recentCommunicationId = UUID.randomUUID();
        CommunicationRecipient oldReceipt = new TransactionTemplate(transactionManager).execute(status -> {
            communications.save(new Communication(
                    recentCommunicationId,
                    "Comunicazione recente",
                    "Contenuto recente",
                    RecipientGroupType.ALL_OPERATORS,
                    Set.of(),
                    CommunicationCategory.INSTITUTIONAL,
                    UUID.randomUUID(),
                    now.minus(100, ChronoUnit.DAYS)));
            CommunicationRecipient receipt = recipients.save(new CommunicationRecipient(
                    recentCommunicationId,
                    RecipientKind.OPERATORE,
                    oldAccount.getId(),
                    "Destinatario Vecchio"));
            recipients.markConfirmed(receipt.getId(), now.minus(90, ChronoUnit.DAYS), oldAccount.getId());
            return receipt;
        });

        UUID oldCommunicationId = UUID.randomUUID();
        new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                communications.save(new Communication(
                        oldCommunicationId,
                        "Vecchia comunicazione",
                        "Contenuto vecchio",
                        RecipientGroupType.ALL_OPERATORS,
                        Set.of(),
                        CommunicationCategory.INSTITUTIONAL,
                        UUID.randomUUID(),
                        now.minus(800, ChronoUnit.DAYS))));

        UUID requesterOrganization = UUID.randomUUID();
        ServiceRequest futureAppointmentRequest = acceptedRequest(requesterOrganization, now, true);
        ServiceRequest expiredAppointmentRequest = acceptedRequest(requesterOrganization, now, true);
        ServiceRequest recentRequest = acceptedRequest(requesterOrganization, now, false);

        AppointmentNotification futureNotification =
                AppointmentNotification.forRequester(futureAppointmentRequest, now);
        UUID futureNotificationReader = UUID.randomUUID();
        futureNotification.markSeenBy(futureNotificationReader);
        appointmentNotifications.save(futureNotification);
        AppointmentNotification expiredNotification =
                AppointmentNotification.forRequester(expiredAppointmentRequest, now);
        UUID expiredNotificationReader = UUID.randomUUID();
        expiredNotification.markSeenBy(expiredNotificationReader);
        appointmentNotifications.save(expiredNotification);
        outcomeNotifications.save(OutcomeNotification.forRequest(futureAppointmentRequest));
        outcomeNotifications.save(OutcomeNotification.forRequest(expiredAppointmentRequest));
        outcomeNotifications.save(OutcomeNotification.forRequest(recentRequest));

        Instant expiredAt = now.minus(800, ChronoUnit.DAYS);
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            entityManager.createNativeQuery("update service_requests set resolved_at = :resolvedAt where id = :id")
                    .setParameter("resolvedAt", expiredAt)
                    .setParameter("id", futureAppointmentRequest.getId())
                    .executeUpdate();
            entityManager.createNativeQuery("update service_requests set resolved_at = :resolvedAt where id = :id")
                    .setParameter("resolvedAt", expiredAt)
                    .setParameter("id", expiredAppointmentRequest.getId())
                    .executeUpdate();
            entityManager.createNativeQuery("update request_appointments set starts_at = :startsAt where request_id = :id")
                    .setParameter("startsAt", now.minus(1, ChronoUnit.DAYS))
                    .setParameter("id", expiredAppointmentRequest.getId())
                    .executeUpdate();
        });

        job.scheduledRun();
        entityManager.clear();

        QuarterlySummaryView summaryAfter = summary(quarter);
        assertThat(summaryAfter.operatorTotals()).isEqualTo(summaryBefore.operatorTotals());
        assertThat(summaryAfter.operators()).hasSize(3);
        assertThat(summaryAfter.operators()).anySatisfy(row -> assertThat(row.lastName()).isNull());
        assertThat(quarterlySheets.findById(expiredSheet.getId()).orElseThrow().isAnonymized()).isTrue();
        assertThat(quarterlySheets.findById(pendingMinisterSheet.getId()).orElseThrow().getLastName())
                .isEqualTo("Cognome In Attesa");
        assertThat(quarterlySheets.findById(recentSheet.getId()).orElseThrow().getLastName())
                .isEqualTo("Cognome Recente");
        assertThat(quarterlySheets.findById(recentSheetForRevokedAccount.getId()).orElseThrow().getLastName())
                .isEqualTo("Cognome Da Conservare");

        assertThat(communications.findById(oldCommunicationId)).isEmpty();
        assertThat(communications.findById(recentCommunicationId)).isPresent();
        UserAccount anonymized = accounts.findById(oldAccount.getId()).orElseThrow();
        assertThat(anonymized.isAnonymized()).isTrue();
        assertThat(anonymized.getUsername()).startsWith("anonimo-");

        Provider anonymizedProvider = providers.findById(providerId).orElseThrow();
        assertThat(anonymizedProvider.getDisplayName()).isEqualTo("Account anonimizzato");
        CommunicationRecipient anonymizedReceipt =
                recipients.findById(oldReceipt.getId()).orElseThrow();
        assertThat(anonymizedReceipt.getConfirmedAt()).isNotNull();
        assertThat(anonymizedReceipt.getConfirmedAt()).isBefore(now.minus(80, ChronoUnit.DAYS));
        assertThat(anonymizedReceipt.getConfirmedByAccountId()).isNull();
        assertThat(anonymizedReceipt.getDisplayName()).isEqualTo("Account anonimizzato");

        assertThat(requests.findByIdForBanco(futureAppointmentRequest.getId())).isPresent();
        assertThat(appointmentNotifications.findByOrganizationId(requesterOrganization))
                .extracting(AppointmentNotification::getRequestId)
                .contains(futureAppointmentRequest.getId());
        assertThat(requests.findByIdForBanco(expiredAppointmentRequest.getId())).isEmpty();
        assertThat(appointmentNotifications.findByOrganizationId(requesterOrganization))
                .extracting(AppointmentNotification::getRequestId)
                .doesNotContain(expiredAppointmentRequest.getId());
        assertThat(seenRows(expiredNotification.getId())).isZero();
        assertThat(seenRows(futureNotification.getId())).isEqualTo(1);
        assertThat(outcomeNotifications.findByOrganizationId(requesterOrganization))
                .extracting(OutcomeNotification::getRequestId)
                .contains(futureAppointmentRequest.getId(), recentRequest.getId())
                .doesNotContain(expiredAppointmentRequest.getId());

        UserAccount stillIdentifiable = accounts.findById(recentAccount.getId()).orElseThrow();
        assertThat(stillIdentifiable.isAnonymized()).isFalse();
        assertThat(stillIdentifiable.getUsername()).isEqualTo(recentAccount.getUsername());
    }

    private ServiceRequest acceptedRequest(UUID organizationId, Instant now, boolean withAppointment) {
        ServiceRequest request = new ServiceRequest(
                organizationId, UUID.randomUUID(), RecipientType.SINGOLO, "Nota sintetica");
        request.takeCharge();
        UUID proposalId = request.proposeToProvider(UUID.randomUUID());
        request.recordAcceptance(proposalId);
        if (withAppointment) {
            request.scheduleAppointment(TestAppointments.valid(), UUID.randomUUID(), now);
        }
        return new TransactionTemplate(transactionManager).execute(status -> requests.save(request));
    }

    private OperatorQuarterlySheet submittedSheet(
            UUID accountId, ReportingQuarter quarter, Instant submittedAt, Instant ministerSubmittedAt, String lastName) {
        OperatorSheetContent content = new OperatorSheetContent(
                "Mario",
                lastName,
                "Napoli",
                LocalDate.of(1985, 8, 1),
                "RSSMRA85M01F839K",
                OperatorEmploymentType.INTERNO,
                OperatorContractType.FULL_TIME_INDETERMINATO,
                OperatorContractLevel.D1,
                new BigDecimal("20.00"),
                new BigDecimal("10.00"),
                10,
                15,
                4,
                Map.of(
                        RecipientCategory.DONNE, 9,
                        RecipientCategory.UOMINI, 6,
                        RecipientCategory.ETA_UNDER_18, 3,
                        RecipientCategory.ETA_18_29, 4,
                        RecipientCategory.ETA_30_64, 5,
                        RecipientCategory.ETA_OVER_65, 3),
                Set.of(ServiceNetworkNode.SERVIZI_SOCIALI_COMUNALI),
                "Collaborazione con ambito comunale.",
                true,
                "Mario " + lastName);
        OperatorQuarterlySheet sheet = OperatorQuarterlySheet.draft(
                accountId, quarter, content, accountId, submittedAt, LocalDate.now());
        sheet.submit(content, accountId, submittedAt, LocalDate.now());
        if (ministerSubmittedAt != null) {
            sheet.recordMinisterSubmission(accountId, ministerSubmittedAt);
        }
        return sheet;
    }

    private QuarterlySummaryView summary(ReportingQuarter quarter) throws Exception {
        MvcResult result = mvc.perform(get("/banco/reporting/summary")
                        .param("quarter", quarter.code())
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andReturn();
        return (QuarterlySummaryView) result.getModelAndView().getModel().get("summary");
    }

    private long seenRows(UUID notificationId) {
        return ((Number) entityManager.createNativeQuery(
                        "select count(*) from request_appointment_notification_seen where notification_id = :id")
                .setParameter("id", notificationId)
                .getSingleResult())
                .longValue();
    }
}
