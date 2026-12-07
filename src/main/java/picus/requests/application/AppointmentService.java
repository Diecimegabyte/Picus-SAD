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
import picus.requests.domain.InvalidTransitionException;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/**
 * Appuntamenti delle richieste già accettate (EPIC-07). Per ora fissa quelli mancanti (US-36, criterio 6); qui
 * andranno spostamento e annullamento (US-38) ed esito (US-41). L'appuntamento fissato insieme all'accettazione resta
 * in {@link RequestService}, perché è la stessa transizione della proposta. Le regole di accesso (ruolo, erogatori
 * dell'utente, Centro PICUS) sono quelle di {@link RequestService}, così le due parti non divergono.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppointmentService {
    private static final Logger LOG = LoggerFactory.getLogger(AppointmentService.class);
    private final ServiceRequestRepository requests;
    private final RequestService access;

    /**
     * Dettaglio di una richiesta accettata da un erogatore dell'utente, con l'appuntamento completo (luogo,
     * referente o collegamento): ci porta l'agenda (US-39). Per le pratiche di altri 404.
     */
    public AssignedRequestView findAssigned(UUID requestId) {
        CurrentUser user = access.currentCandidate();
        return access.assignedView(acceptedByCandidate(user, requestId), access.answerableProviderIds(user));
    }

    /** Richiesta accettata dal candidato ancora senza appuntamento. */
    public AppointmentTarget findAcceptedWithoutAppointment(UUID requestId) {
        ServiceRequest request = acceptedByCandidate(access.currentCandidate(), requestId);
        return access.target(request, null, requireMissingAppointment(request));
    }

    /** Il candidato fissa l'appuntamento di una richiesta che ha già accettato. */
    @Transactional
    public void scheduleAsCandidate(UUID requestId, AppointmentDetails appointment) {
        CurrentUser user = access.currentCandidate();
        schedule(acceptedByCandidate(user, requestId), appointment, user);
    }

    /** Richiesta accettata dal Centro PICUS ancora senza appuntamento: lo fissa il Banco. */
    public AppointmentTarget findAcceptedWithoutAppointmentForBanco(UUID id) {
        ServiceRequest request = acceptedByCentro(id);
        return access.target(request, null, request.acceptedProviderId().orElseThrow());
    }

    /** Il Banco fissa l'appuntamento di una richiesta già accettata dal Centro PICUS. */
    @Transactional
    public void scheduleForBanco(UUID id, AppointmentDetails appointment) {
        CurrentUser user = access.requireRole(UserRole.OPERATORE_BANCO);
        schedule(acceptedByCentro(id), appointment, user);
    }

    /** Pratica accettata da un erogatore dell'utente; per tutte le altre 404, come le proposte altrui. */
    private ServiceRequest acceptedByCandidate(CurrentUser user, UUID requestId) {
        List<UUID> providerIds = access.answerableProviderIds(user);
        ServiceRequest request = providerIds.isEmpty() ? null
            : requests.findByIdWithProposalsOf(requestId, providerIds).orElse(null);
        if (request == null || request.acceptedProviderId().filter(providerIds::contains).isEmpty()) {
            LOG.warn("Appuntamento negato: userId={}, requestId={}", user.userId(), requestId);
            throw new RequestNotFoundException();
        }
        return request;
    }

    /** Pratica accettata dal Centro PICUS senza appuntamento; per un erogatore con account lo fissa lui. */
    private ServiceRequest acceptedByCentro(UUID id) {
        access.requireRole(UserRole.OPERATORE_BANCO);
        ServiceRequest request = requests.findByIdForBanco(id).orElseThrow(RequestNotFoundException::new);
        if (!access.isWithoutAccount(requireMissingAppointment(request))) {
            throw new IllegalArgumentException("L'appuntamento lo fissa l'erogatore dal proprio account.");
        }
        return request;
    }

    /** Erogatore della richiesta accettata che non ha ancora un appuntamento. */
    private static UUID requireMissingAppointment(ServiceRequest request) {
        if (request.getStatus() != RequestStatus.ACCETTATA) {
            throw new InvalidTransitionException("La richiesta non è accettata.");
        }
        if (request.getAppointment().isPresent()) {
            throw new InvalidTransitionException("L'appuntamento di questa richiesta è già fissato.");
        }
        return request.acceptedProviderId()
            .orElseThrow(() -> new InvalidTransitionException("La richiesta non ha un erogatore che ha accettato."));
    }

    // Nessuna nuova notifica dell'esito: esiste già. Quella con data e ora è di US-37 (#216).
    private void schedule(ServiceRequest request, AppointmentDetails appointment, CurrentUser user) {
        request.scheduleAppointment(appointment, user.userId(), Instant.now());
        requests.save(request);
        access.audit("APPUNTAMENTO_FISSATO", request.getId(), null);
    }
}
