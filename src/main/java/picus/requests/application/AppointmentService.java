package picus.requests.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.CurrentUser;
import picus.identity.api.UserRole;
import picus.requests.domain.AppointmentDetails;
import picus.requests.domain.AppointmentOutcome;
import picus.requests.domain.AppointmentOutcomeDetails;
import picus.requests.domain.InvalidTransitionException;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/**
 * Appuntamenti delle richieste già accettate (EPIC-07). Li fissa il Banco, per qualunque erogatore (US-42): l'erogatore
 * accetta e poi vede l'appuntamento in sola lettura. Qui andranno spostamento e annullamento (US-38) ed esito (US-41).
 * Le regole di accesso (ruolo, erogatori dell'utente) sono quelle di {@link RequestService}, così le due parti non
 * divergono.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppointmentService {
    private static final Logger LOG = LoggerFactory.getLogger(AppointmentService.class);
    private final ServiceRequestRepository requests;
    private final RequestService access;
    private final AppointmentNotificationService notifications;

    /**
     * Dettaglio di una richiesta accettata da un erogatore dell'utente, con l'appuntamento completo (luogo,
     * referente o collegamento): ci porta l'agenda (US-39). Per le pratiche di altri 404.
     */
    public AssignedRequestView findAssigned(UUID requestId) {
        CurrentUser user = access.currentCandidate();
        return access.assignedView(acceptedByCandidate(user, requestId), access.answerableProviderIds(user));
    }

    /** Richieste accettate che aspettano l'appuntamento, dalla prima accettata (US-42, criterio 7). */
    public List<AppointmentToSchedule> listToScheduleForBanco() {
        access.requireRole(UserRole.OPERATORE_BANCO);
        return requests.findAcceptedWithoutAppointmentForBanco().stream()
            .map(request -> new AppointmentToSchedule(request.getId(), RequestReference.format(request.getNumber()),
                access.measureNameOf(request), access.providerNameOf(request.acceptedProviderId().orElseThrow()),
                request.getResolvedAt()))
            .toList();
    }

    /** Contatore del menu Banco: richieste accettate senza appuntamento. */
    public long countToScheduleForBanco() {
        access.requireRole(UserRole.OPERATORE_BANCO);
        return requests.countAcceptedWithoutAppointmentForBanco();
    }

    /** Richiesta accettata ancora senza appuntamento: lo fissa il Banco. */
    public AppointmentTarget findAcceptedWithoutAppointmentForBanco(UUID id) {
        ServiceRequest request = acceptedForBanco(id);
        return access.target(request, null, requireMissingAppointment(request));
    }

    /**
     * Il Banco fissa l'appuntamento di una richiesta accettata e lo notifica all'OPT richiedente e all'erogatore.
     * Due operatori che fissano insieme: vince il primo, l'altro trova la versione cambiata.
     */
    @Transactional
    public void scheduleForBanco(UUID id, AppointmentDetails appointment) {
        CurrentUser user = access.requireRole(UserRole.OPERATORE_BANCO);
        ServiceRequest request = requests.findByIdForBanco(id).orElseThrow(RequestNotFoundException::new);
        requireMissingAppointment(request);
        Instant now = Instant.now();
        request.scheduleAppointment(appointment, user.userId(), now);
        requests.save(request);
        notifications.notifyScheduled(request, now);
        access.audit("APPUNTAMENTO_FISSATO", request.getId(), null);
    }

    /**
     * Il Banco registra insieme l'accettazione del Centro PICUS e l'appuntamento (US-42, criterio 8), poi lo notifica
     * all'OPT richiedente. Se un dato non è valido non si salva nulla.
     */
    @Transactional
    public void acceptForCentro(UUID id, UUID proposalId, AppointmentDetails appointment) {
        access.recordAcceptance(id, proposalId, appointment);
        ServiceRequest request = requests.findByIdForBanco(id).orElseThrow(RequestNotFoundException::new);
        notifications.notifyScheduled(request, request.getAppointment().orElseThrow().getCreatedAt());
    }

    /**
     * L'erogatore con account (OPT erogatrice o Operatore pagato dal Banco) registra l'esito dopo l'orario
     * dell'appuntamento (US-41). Se «Svolto», notifica l'OPT richiedente; se «Non svolto», la pratica torna
     * «Appuntamento da fissare» per il Banco.
     */
    @Transactional
    public void recordOutcomeAsCandidate(UUID requestId, String appointmentId, AppointmentOutcomeDetails outcome) {
        CurrentUser user = access.currentCandidate();
        ServiceRequest request = acceptedByCandidate(user, requestId);
        recordOutcome(request, parseAppointmentId(appointmentId), outcome, user.userId());
    }

    /** Per il Centro PICUS (senza account), l'esito dell'appuntamento lo registra il Banco (US-41). */
    @Transactional
    public void recordOutcomeForCentro(UUID requestId, String appointmentId, AppointmentOutcomeDetails outcome) {
        CurrentUser user = access.requireRole(UserRole.OPERATORE_BANCO);
        ServiceRequest request = requests.findByIdForBanco(requestId).orElseThrow(RequestNotFoundException::new);
        if (request.getStatus() != RequestStatus.ACCETTATA) {
            throw new InvalidTransitionException("La richiesta non è accettata.");
        }
        UUID providerId = request.acceptedProviderId()
            .orElseThrow(() -> new InvalidTransitionException("La richiesta non ha un erogatore che ha accettato."));
        if (!access.isWithoutAccount(providerId)) {
            throw new InvalidTransitionException("L'esito di questo appuntamento lo registra l'erogatore dal proprio account.");
        }
        recordOutcome(request, parseAppointmentId(appointmentId), outcome, user.userId());
    }

    private static UUID parseAppointmentId(String appointmentId) {
        if (appointmentId == null || appointmentId.isBlank()) {
            throw new InvalidTransitionException("Appuntamento non indicato. Aggiornare la pagina.");
        }
        try {
            return UUID.fromString(appointmentId.trim());
        } catch (IllegalArgumentException e) {
            throw new InvalidTransitionException("Appuntamento non valido. Aggiornare la pagina.");
        }
    }

    private void recordOutcome(ServiceRequest request, UUID appointmentId, AppointmentOutcomeDetails outcome, UUID userId) {
        Instant now = Instant.now();
        request.recordAppointmentOutcome(appointmentId, outcome, userId, now);
        requests.save(request);
        if (outcome.outcome() == AppointmentOutcome.SVOLTO) {
            notifications.notifyCompleted(request, now);
            access.audit("APPUNTAMENTO_SVOLTO", request.getId(), null);
        } else {
            access.audit("APPUNTAMENTO_NON_SVOLTO", request.getId(), null);
        }
    }

    /** Pratica accettata da un erogatore dell'utente; per tutte le altre 404, come le proposte altrui. */
    private ServiceRequest acceptedByCandidate(CurrentUser user, UUID requestId) {
        List<UUID> providerIds = access.answerableProviderIds(user);
        ServiceRequest request = providerIds.isEmpty() ? null
            : requests.findByIdWithProposalsOf(requestId, providerIds).orElse(null);
        if (request == null || request.acceptedProviderId().filter(providerIds::contains).isEmpty()) {
            LOG.warn("Richiesta assegnata negata: userId={}, requestId={}", user.userId(), requestId);
            throw new RequestNotFoundException();
        }
        return request;
    }

    private ServiceRequest acceptedForBanco(UUID id) {
        access.requireRole(UserRole.OPERATORE_BANCO);
        return requests.findByIdForBanco(id).orElseThrow(RequestNotFoundException::new);
    }

    /** Erogatore della richiesta accettata che non ha ancora un appuntamento. */
    private static UUID requireMissingAppointment(ServiceRequest request) {
        if (request.getStatus() != RequestStatus.ACCETTATA) {
            throw new InvalidTransitionException("La richiesta non è accettata.");
        }
        if (request.getAppointment().isPresent()) {
            if (request.getAppointment().get().isHeld()) {
                throw new InvalidTransitionException("L'appuntamento di questa richiesta si è già svolto.");
            }
            throw new InvalidTransitionException("L'appuntamento di questa richiesta è già fissato.");
        }
        return request.acceptedProviderId()
            .orElseThrow(() -> new InvalidTransitionException("La richiesta non ha un erogatore che ha accettato."));
    }
}