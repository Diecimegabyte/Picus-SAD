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
import picus.requests.domain.Appointment;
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
        ServiceRequest request = acceptedForBanco(id);
        requireMissingAppointment(request);
        Instant now = Instant.now();
        request.scheduleAppointment(appointment, user.userId(), now);
        requests.save(request);
        notifications.notifyScheduled(request, now);
        access.audit("APPUNTAMENTO_FISSATO", request.getId(), null);
    }

    /** Il Banco sposta un appuntamento futuro, aggiornando e notificando entrambe le parti. */
    @Transactional
    public void moveForBanco(UUID id, AppointmentDetails appointment) {
        CurrentUser user = access.requireRole(UserRole.OPERATORE_BANCO);
        ServiceRequest request = acceptedForBanco(id);
        Appointment oldAppointment = request.getAppointment()
            .orElseThrow(() -> new InvalidTransitionException("Non esiste un appuntamento da spostare."));
        Instant oldStartsAt = oldAppointment.getStartsAt();
        Instant now = Instant.now();
        request.moveAppointment(appointment, user.userId(), user.username(), now);
        requests.save(request);
        notifications.notifyMoved(request, oldStartsAt, now);
        access.audit("APPUNTAMENTO_SPOSTATO", request.getId(), null);
    }

    /** Il Banco annulla un appuntamento futuro dopo la conferma della pagina. */
    @Transactional
    public void cancelForBanco(UUID id, String reason) {
        CurrentUser user = access.requireRole(UserRole.OPERATORE_BANCO);
        ServiceRequest request = acceptedForBanco(id);
        Appointment oldAppointment = request.getAppointment()
            .orElseThrow(() -> new InvalidTransitionException("Non esiste un appuntamento da annullare."));
        Instant oldStartsAt = oldAppointment.getStartsAt();
        picus.requests.domain.AppointmentMode oldMode = oldAppointment.getMode();
        Instant now = Instant.now();
        request.cancelAppointment(reason, user.userId(), user.username(), now);
        requests.save(request);
        notifications.notifyCancelled(request, oldStartsAt, oldMode, reason, now);
        access.audit("APPUNTAMENTO_ANNULLATO", request.getId(), null);
    }

    /** Dati precompilati dello spostamento. */
    public AppointmentTarget findAppointmentForBanco(UUID id) {
        ServiceRequest request = acceptedForBanco(id);
        return access.target(request, null, request.acceptedProviderId()
            .orElseThrow(() -> new InvalidTransitionException("La richiesta non ha un erogatore che ha accettato.")));
    }

    /** Form iniziale con i dati dell'appuntamento esistente. */
    public AppointmentDetails existingDetailsForBanco(UUID id) {
        ServiceRequest request = acceptedForBanco(id);
        Appointment appointment = request.getAppointment()
            .orElseThrow(() -> new InvalidTransitionException("Non esiste un appuntamento da spostare."));
        if (!appointment.getStartsAt().isAfter(Instant.now())) {
            throw new InvalidTransitionException("Un appuntamento passato non può essere spostato.");
        }
        return new AppointmentDetails(appointment.getStartsAt(), appointment.getMode(), appointment.getPlace(),
            appointment.getContactPerson(), appointment.getVideoLink());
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
            throw new InvalidTransitionException("L'appuntamento di questa richiesta è già fissato.");
        }
        return request.acceptedProviderId()
            .orElseThrow(() -> new InvalidTransitionException("La richiesta non ha un erogatore che ha accettato."));
    }
}
