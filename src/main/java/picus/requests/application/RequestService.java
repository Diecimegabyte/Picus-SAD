package picus.requests.application;

import java.util.List;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderView;
import picus.requests.domain.OutcomeNotification;
import picus.requests.domain.Appointment;
import picus.requests.domain.OutcomeNotificationRepository;
import picus.requests.domain.InvalidTransitionException;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/** Casi d'uso separati OPT/Banco; nessuna dipendenza dagli interni di identity o da JPA. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RequestService {
    private static final Logger LOG = LoggerFactory.getLogger(RequestService.class);
    private final ServiceRequestRepository requests;
    private final IdentityQueryService identity;
    private final CatalogQueryService catalog;
    private final ProviderQueryService providers;
    private final OutcomeNotificationRepository notifications;

    @Transactional
    public UUID submitRequest(SubmitRequestCommand command) {
        UUID organizationId = optOrganization();
        if (!catalog.activeMeasures().stream().anyMatch(measure -> measure.id().equals(command.measureId()))) {
            throw new IllegalArgumentException("Selezionare una misura disponibile.");
        }
        ServiceRequest request = requests.save(new ServiceRequest(organizationId,
            command.measureId(), command.recipientType(), command.note()));
        audit("INVIATA", request.getId(), null);
        return request.getId();
    }

    public List<RequestDetails> listForOpt() {
        return requests.findByOrganizationId(optOrganization()).stream().map(this::details).toList();
    }

    public Optional<RequestDetails> findForOpt(UUID id) {
        return findEntityForOpt(id).map(this::details);
    }

    public List<RequestDetails> listForBanco() {
        requireRole(UserRole.OPERATORE_BANCO);
        return requests.findAllForBanco().stream()
            .map(this::details).toList();
    }

    public Optional<BancoRequestDetails> findForBanco(UUID id) {
        requireRole(UserRole.OPERATORE_BANCO);
        UUID nextInQueue = nextInQueueForBanco().orElse(null);
        return requests.findByIdForBanco(id).map(request -> {
            List<ProposalDetails> proposals = request.getProposals().stream()
                .map(p -> new ProposalDetails(p.getId(), p.getProviderId(),
                    providers.findById(p.getProviderId()).map(ProviderView::displayName)
                        .orElse("Erogatore non presente nell'elenco"),
                    p.getProposedAt(),
                    p.getResolvedAt(), p.getStatus(),
                    p.getAppointment() == null ? null : p.getAppointment().getScheduledAt(),
                    p.getAppointment() == null ? null : p.getAppointment().getLocation())).toList();
            ProposalDetails pending = proposals.stream()
                .filter(p -> p.id().equals(request.getPendingProposalId())).findFirst().orElse(null);
            List<ProviderView> candidates = providers.findProvidersOffering(
                request.getMeasureId(), request.getOrganizationId());
            // Il suggerito è il primo candidato della lista non filtrata: il filtro della pagina non lo sposta.
            UUID suggested = candidates.isEmpty() ? null : candidates.get(0).id();
            return new BancoRequestDetails(details(request), proposals, pending, candidates, suggested,
                actionsFor(request, pending, nextInQueue, candidates));
        });
    }

    private static BancoActions actionsFor(ServiceRequest request, ProposalDetails pending, UUID nextInQueue,
            List<ProviderView> candidates) {
        boolean submitted = request.getStatus() == RequestStatus.INVIATA;
        boolean inProgress = request.getStatus() == RequestStatus.IN_LAVORAZIONE;
        boolean first = Objects.equals(request.getId(), nextInQueue);
        return new BancoActions(
            submitted && first,
            submitted && !first,
            inProgress,
            inProgress && pending == null && !candidates.isEmpty(),
            inProgress && pending != null,
            inProgress);
    }

    // shortcut: legge tutta la coda a ogni dettaglio, sostituire con una query dedicata (senza lock) se la coda cresce.
    public Optional<UUID> nextInQueueForBanco() {
        return listForBanco().stream().filter(r -> r.status() == RequestStatus.INVIATA).findFirst().map(RequestDetails::id);
    }

    @Transactional
    public void takeCharge(UUID id) {
        requireRole(UserRole.OPERATORE_BANCO);
        // La query attende la prima riga: non usa SKIP LOCKED, che permetterebbe di scavalcarla.
        var first = requests.findOldestSubmittedForBanco();
        if (first.isEmpty() || !first.get().getId().equals(id)) {
            if (requests.findByIdForBanco(id).isEmpty()) throw new RequestNotFoundException();
            throw new InvalidTransitionException("Prendere in carico la prima richiesta Inviata della coda.");
        }
        var request = first.get();
        request.takeCharge();
        requests.save(request);
        audit("IN_LAVORAZIONE", id, null);
    }

    @Transactional
    public UUID proposeToProvider(UUID id, UUID providerId) {
        return proposeToProvider(id, providerId, null);
    }

    @Transactional
    public UUID proposeToProvider(UUID id, UUID providerId, Appointment appointment) {
        return changeForBanco(id, "PROPOSTA", request -> {
            boolean offersMeasure = providers.findProvidersOffering(request.getMeasureId()).stream()
                .anyMatch(provider -> provider.id().equals(providerId));
            if (!offersMeasure) {
                throw new IllegalArgumentException("Selezionare un erogatore che offre la misura richiesta.");
            }
            return request.proposeToProvider(providerId, appointment);
        });
    }

    @Transactional
    public void recordProviderRefusal(UUID id, UUID proposalId) {
        changeForBanco(id, "RIFIUTO_CANDIDATO", request -> {
            request.recordProviderRefusal(proposalId);
            return proposalId;
        });
    }

    @Transactional
    public void recordAcceptance(UUID id, UUID proposalId) {
        changeForBanco(id, "ACCETTATA", request -> {
            request.recordAcceptance(proposalId);
            return proposalId;
        });
    }

    @Transactional
    public void rejectRequest(UUID id, String reason) {
        changeForBanco(id, "RIFIUTATA", request -> {
            UUID cancelledProposalId = request.getPendingProposalId();
            request.reject(reason);
            return cancelledProposalId;
        });
    }

    public List<OperatorProposalDetails> listForOperator() {
        requireRole(UserRole.OPERATORE_PAGATO_DAL_BANCO);
        return providers.findForCurrentOperator().map(provider ->
            requests.findByProviderIdForOperator(provider.id()).stream()
                .flatMap(request -> request.getProposals().stream()
                    .filter(proposal -> proposal.getProviderId().equals(provider.id()))
                    .map(proposal -> {
                        Appointment appointment = proposal.getAppointment();
                        return new OperatorProposalDetails(request.getId(), proposal.getId(),
                            catalog.findById(request.getMeasureId()).map(MeasureView::name)
                                .orElse("Misura non presente nel catalogo"),
                            request.getRecipientType(), request.getNote().getValue(), proposal.getProposedAt(),
                            proposal.getStatus(), appointment == null ? null : appointment.getScheduledAt(),
                            appointment == null ? null : appointment.getLocation(),
                            proposal.getId().equals(request.getPendingProposalId()));
                    }))
                .sorted(Comparator.comparing(OperatorProposalDetails::canRespond).reversed()
                    .thenComparing(OperatorProposalDetails::proposedAt, Comparator.reverseOrder()))
                .toList()).orElseGet(List::of);
    }

    @Transactional
    public void acceptForOperator(UUID id, UUID proposalId, Appointment appointment) {
        ServiceRequest request = findForOperatorResponse(id, proposalId);
        request.acceptByOperator(proposalId, appointment);
        requests.save(request);
        notifications.save(OutcomeNotification.forRequest(request));
        audit("ACCETTATA_OPERATORE", id, proposalId);
    }

    @Transactional
    public void refuseForOperator(UUID id, UUID proposalId) {
        ServiceRequest request = findForOperatorResponse(id, proposalId);
        request.recordProviderRefusal(proposalId);
        requests.save(request);
        audit("RIFIUTO_OPERATORE", id, proposalId);
    }

    private ServiceRequest findForOperatorResponse(UUID id, UUID proposalId) {
        requireRole(UserRole.OPERATORE_PAGATO_DAL_BANCO);
        UUID providerId = providers.findForCurrentOperator().map(ProviderView::id)
            .orElseThrow(RequestNotFoundException::new);
        return requests.findByIdAndProposalForOperator(id, proposalId, providerId)
            .orElseThrow(RequestNotFoundException::new);
    }

    // Usato anche dall'API del modulo, con gli stessi vincoli delle pagine.
    Optional<ServiceRequest> findEntityForOpt(UUID id) {
        UUID organizationId = optOrganization();
        Optional<ServiceRequest> result = requests.findByIdAndOrganizationId(id, organizationId);
        if (result.isEmpty()) { audit("LETTURA_NEGATA_O_ASSENTE", id, null); }
        return result;
    }

    List<ServiceRequest> entitiesForOpt(UUID requestedOrganizationId) {
        UUID currentOrganizationId = optOrganization();
        if (!currentOrganizationId.equals(requestedOrganizationId)) {
            audit("ORGANIZZAZIONE_NEGATA", null, null);
            throw new AccessDeniedException("Accesso non consentito.");
        }
        return requests.findByOrganizationId(currentOrganizationId);
    }

    private UUID optOrganization() {
        CurrentUser user = requireRole(UserRole.OPERATORE_OPT);
        if (user.organizationId() == null) {
            throw new AccessDeniedException("Organizzazione obbligatoria.");
        }
        return user.organizationId();
    }

    private CurrentUser requireRole(UserRole role) {
        CurrentUser user = identity.currentUser();
        if (user.role() != role) {
            LOG.warn("Accesso alle richieste negato: userId={}, ruoloRichiesto={}", user.userId(), role);
            throw new AccessDeniedException("Accesso non consentito.");
        }
        return user;
    }

    private UUID changeForBanco(UUID id, String event, Function<ServiceRequest, UUID> change) {
        requireRole(UserRole.OPERATORE_BANCO);
        ServiceRequest request = requests.findByIdForBanco(id)
            .orElseThrow(() -> new RequestNotFoundException());
        UUID proposalId = change.apply(request);
        requests.save(request);
        if (request.getStatus() == RequestStatus.ACCETTATA || request.getStatus() == RequestStatus.RIFIUTATA) {
            notifications.save(OutcomeNotification.forRequest(request));
        }
        audit(event, id, proposalId);
        return proposalId;
    }

    private void audit(String event, UUID requestId, UUID proposalId) {
        // Mai contenuto della nota o motivazione nei log. Nessuna retention arbitraria.
        LOG.info("Evento richieste: evento={}, userId={}, requestId={}, proposalId={}",
            event, identity.currentUser().userId(), requestId, proposalId);
    }

    private RequestDetails details(ServiceRequest request) {
        String measureName = catalog.findById(request.getMeasureId()).map(MeasureView::name)
            .orElse("Misura non presente nel catalogo");
        return new RequestDetails(request.getId(), request.getMeasureId(), measureName, request.getRecipientType(),
            request.getNote().getValue(), request.getStatus(), request.getCreatedAt(), request.getRejectionReason(),
            request.acceptedAppointment() == null ? null : request.acceptedAppointment().getScheduledAt(),
            request.acceptedAppointment() == null ? null : request.acceptedAppointment().getLocation());
    }
}
