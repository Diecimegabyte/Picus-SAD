package picus.requests.application;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.AccountDataSection;
import picus.identity.api.AccountPrivacyParticipant;
import picus.requests.TestAppointments;
import picus.requests.domain.AppointmentNotification;
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/**
 * Export e anonimizzazione delle notifiche degli appuntamenti (US-42, #175): l'account ritrova le sue consultazioni e
 * le notifiche indirizzate a lui; dopo l'anonimizzazione il suo UUID non resta in nessuna delle due tabelle, mentre
 * pratica e notifiche dell'OPT restano.
 */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:appointment-privacy", "picus.demo.requests=false"})
@Transactional
class RequestsAppointmentPrivacyParticipantTests {
    static final UUID REQUESTER_ORG = UUID.randomUUID();
    static final UUID OPERATOR_ACCOUNT = UUID.randomUUID();
    static final UUID OPT_USER = UUID.randomUUID();
    static final UUID OTHER_OPT_USER = UUID.randomUUID();

    @Autowired RequestsAppointmentPrivacyParticipant participant;
    @Autowired List<AccountPrivacyParticipant> participants;
    @Autowired ServiceRequestRepository requests;
    @Autowired picus.requests.domain.AppointmentNotificationRepository notifications;
    @Autowired EntityManager entityManager;
    AppointmentNotification forRequester;
    AppointmentNotification forOperator;
    Instant seenAt;

    @BeforeEach void scheduledAppointment() {
        var request = new ServiceRequest(REQUESTER_ORG, UUID.randomUUID(), RecipientType.SINGOLO, "Nota della pratica");
        request.takeCharge();
        UUID proposal = request.proposeToProvider(UUID.randomUUID());
        request.recordAcceptance(proposal);
        Instant now = Instant.now();
        request.scheduleAppointment(TestAppointments.valid(), UUID.randomUUID(), now);
        request = requests.save(request);
        forRequester = AppointmentNotification.forRequester(request, now);
        forRequester.markSeenBy(OPT_USER);
        forRequester.markSeenBy(OTHER_OPT_USER);
        forOperator = AppointmentNotification.forProvider(request, null, OPERATOR_ACCOUNT, now);
        forOperator.markSeenBy(OPERATOR_ACCOUNT);
        notifications.save(forRequester);
        notifications.save(forOperator);
        flushAndClear();
        seenAt = notifications.findByAccountId(OPERATOR_ACCOUNT).getFirst().seenAtBy(OPERATOR_ACCOUNT).orElseThrow();
    }

    void flushAndClear() { entityManager.flush(); entityManager.clear(); }

    static Map<String, String> fields(AccountDataSection.Entry entry) {
        return entry.fields().stream()
            .collect(Collectors.toMap(AccountDataSection.Field::key, AccountDataSection.Field::value));
    }

    long seenRows(UUID userId) {
        return ((Number) entityManager.createNativeQuery(
                "select count(*) from request_appointment_notification_seen where user_id = ?1")
            .setParameter(1, userId).getSingleResult()).longValue();
    }

    @Test void isOneOfTheAccountPrivacyParticipants() {
        assertThat(participants).contains(participant);
    }

    @Test void exportOfTheOperatorHasTheNotificationAddressedToTheAccountAndWhenItWasSeen() {
        AccountDataSection section = participant.exportAccountData(OPERATOR_ACCOUNT, null);

        assertThat(section.section()).isEqualTo("requests_appointment_notifications");
        assertThat(section.entries()).singleElement().satisfies(entry -> assertThat(fields(entry))
            .containsEntry("notificationId", forOperator.getId().toString())
            .containsEntry("requestId", forOperator.getRequestId().toString())
            .containsEntry("recipient", "ACCOUNT")
            .containsEntry("mode", forOperator.getMode().name())
            .containsEntry("seenAt", seenAt.toString()));
    }

    @Test void exportOfAnOptUserHasOnlyItsOwnConsultation() {
        AccountDataSection section = participant.exportAccountData(OPT_USER, REQUESTER_ORG);

        assertThat(section.entries()).singleElement().satisfies(entry -> assertThat(fields(entry))
            .containsEntry("notificationId", forRequester.getId().toString())
            .containsEntry("recipient", "ORGANIZATION")
            .containsKey("seenAt"));
        assertThat(participant.exportAccountData(UUID.randomUUID(), REQUESTER_ORG).entries()).isEmpty();
    }

    @Test void anonymizingTheOperatorRemovesItsNotificationsAndKeepsTheOptOnes() {
        participant.anonymizeAccountData(OPERATOR_ACCOUNT);
        flushAndClear();

        assertThat(notifications.findByAccountId(OPERATOR_ACCOUNT)).isEmpty();
        assertThat(seenRows(OPERATOR_ACCOUNT)).isZero();
        assertThat(notifications.findByOrganizationId(REQUESTER_ORG)).singleElement()
            .satisfies(n -> assertThat(n.isUnseenBy(OPT_USER)).isFalse());
        assertThat(requests.findByIdForBanco(forRequester.getRequestId()).orElseThrow().getAppointment()).isPresent();
        assertThat(participant.exportAccountData(OPERATOR_ACCOUNT, null).entries()).isEmpty();
    }

    @Test void anonymizingAnOptUserRemovesOnlyItsConsultation() {
        participant.anonymizeAccountData(OPT_USER);
        flushAndClear();

        assertThat(seenRows(OPT_USER)).isZero();
        assertThat(notifications.findByOrganizationId(REQUESTER_ORG)).singleElement().satisfies(n -> {
            assertThat(n.isUnseenBy(OPT_USER)).isTrue();
            assertThat(n.isUnseenBy(OTHER_OPT_USER)).isFalse();
        });
        assertThat(participant.exportAccountData(OPT_USER, REQUESTER_ORG).entries()).isEmpty();
    }
}
