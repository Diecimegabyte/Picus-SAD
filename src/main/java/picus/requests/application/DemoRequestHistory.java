package picus.requests.application;

import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.IdentityQueryService;
import picus.requests.domain.AppointmentDetails;
import picus.requests.domain.AppointmentNotification;
import picus.requests.domain.AppointmentNotificationRepository;
import picus.requests.domain.AppointmentOutcome;
import picus.requests.domain.AppointmentOutcomeDetails;
import picus.requests.domain.OutcomeNotification;
import picus.requests.domain.OutcomeNotificationRepository;
import picus.requests.domain.ServiceRequestRepository;

/**
 * Solo per i dati demo: accettazioni con appuntamenti già passati, o senza appuntamento, in attesa che il Banco
 * lo fissi (US-42). I casi d'uso di {@link RequestService} non lo permettono, quindi il seed li scrive qui, con le
 * regole del dominio e la stessa notifica dell'esito. Chi agisce è l'utente del contesto di sicurezza del seed.
 */
@Component
@Profile("demo")
@RequiredArgsConstructor
class DemoRequestHistory {
    private final ServiceRequestRepository requests;
    private final OutcomeNotificationRepository notifications;
    private final AppointmentNotificationRepository appointmentNotifications;
    private final IdentityQueryService identity;

    /**
     * @param appointment {@code null} per una pratica ancora «Da fissare»
     * @param now istante in cui l'appuntamento risulta fissato: deve precederlo
     */
    @Transactional
    void accept(UUID requestId, UUID proposalId, AppointmentDetails appointment, Instant now) {
        var request = requests.findByIdForBanco(requestId).orElseThrow();
        if (appointment == null) {
            request.recordAcceptance(proposalId);
        } else {
            request.recordAcceptance(proposalId, appointment, identity.currentUser().userId(), now);
        }
        requests.save(request);
        notifications.save(OutcomeNotification.forRequest(request));
    }

    /** Registra l'esito di un appuntamento passato nei dati demo, inclusa l'eventuale notifica «Svolto». */
    @Transactional
    void recordOutcome(UUID requestId, AppointmentOutcomeDetails outcome, Instant now) {
        var request = requests.findByIdForBanco(requestId).orElseThrow();
        UUID appointmentId = request.getAppointment().map(appointment -> appointment.getId()).orElse(null);
        request.recordAppointmentOutcome(appointmentId, outcome, identity.currentUser().userId(), now);
        requests.save(request);
        if (outcome.outcome() == AppointmentOutcome.SVOLTO) {
            appointmentNotifications.save(AppointmentNotification.forCompleted(request, now));
        }
    }
}