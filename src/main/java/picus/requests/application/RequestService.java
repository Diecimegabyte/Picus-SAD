package picus.requests.application;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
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
    private final DemoRequestReferences references;

    @Transactional
    public UUID submitRequest(SubmitRequestCommand command) {
        UUID organizationId = optOrganization();
        if (!references.hasMeasure(command.measureId())) {
            throw new IllegalArgumentException("Selezionare una misura disponibile.");
        }
        ServiceRequest request = requests.save(new ServiceRequest(organizationId,
            command.measureId(), command.recipientType(), command.note()));
        audit("INVIATA", request.getId());
        return request.getId();
    }

    public List<RequestDetails> listForOpt() {
        return requests.findByOrganizationId(optOrganization()).stream().map(RequestService::details).toList();
    }

    public Optional<RequestDetails> findForOpt(UUID id) {
        return findEntityForOpt(id).map(RequestService::details);
    }

    public List<RequestDetails> listForBanco() {
        requireRole(UserRole.OPERATORE_BANCO);
        return requests.findAllForBanco().stream()
            .sorted(Comparator.comparing(ServiceRequest::getCreatedAt).thenComparing(ServiceRequest::getId))
            .map(RequestService::details).toList();
    }

    public Optional<RequestDetails> findForBanco(UUID id) {
        requireRole(UserRole.OPERATORE_BANCO);
        return requests.findByIdForBanco(id).map(RequestService::details);
    }

    @Transactional
    public void takeCharge(UUID id) { changeForBanco(id, "IN_LAVORAZIONE", ServiceRequest::takeCharge); }

    @Transactional
    public void proposeToProvider(UUID id, UUID providerId) {
        requireRole(UserRole.OPERATORE_BANCO);
        if (!references.hasProvider(providerId)) {
            throw new IllegalArgumentException("Selezionare un erogatore disponibile.");
        }
        changeForBanco(id, "PROPOSTA", request -> request.proposeToProvider(providerId));
    }

    @Transactional
    public void recordProviderRefusal(UUID id, UUID providerId) {
        changeForBanco(id, "RIFIUTO_CANDIDATO", request -> request.recordProviderRefusal(providerId));
    }

    @Transactional
    public void recordAcceptance(UUID id, UUID providerId) {
        changeForBanco(id, "ACCETTATA", request -> request.recordAcceptance(providerId));
    }

    @Transactional
    public void rejectRequest(UUID id, String reason) {
        changeForBanco(id, "RIFIUTATA", request -> request.reject(reason));
    }

    // Usato anche dall'API del modulo, con gli stessi vincoli delle pagine.
    Optional<ServiceRequest> findEntityForOpt(UUID id) {
        UUID organizationId = optOrganization();
        Optional<ServiceRequest> result = requests.findByIdAndOrganizationId(id, organizationId);
        if (result.isEmpty()) { audit("LETTURA_NEGATA_O_ASSENTE", id); }
        return result;
    }

    List<ServiceRequest> entitiesForOpt(UUID requestedOrganizationId) {
        UUID currentOrganizationId = optOrganization();
        if (!currentOrganizationId.equals(requestedOrganizationId)) {
            audit("ORGANIZZAZIONE_NEGATA", null);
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

    private void changeForBanco(UUID id, String event, Consumer<ServiceRequest> change) {
        requireRole(UserRole.OPERATORE_BANCO);
        ServiceRequest request = requests.findByIdForBanco(id)
            .orElseThrow(() -> new RequestNotFoundException());
        change.accept(request);
        requests.save(request);
        audit(event, id);
    }

    private void audit(String event, UUID requestId) {
        // Mai contenuto della nota o motivazione nei log. Nessuna retention arbitraria.
        LOG.info("Evento richieste: evento={}, userId={}, requestId={}",
            event, identity.currentUser().userId(), requestId);
    }

    private static RequestDetails details(ServiceRequest request) {
        return new RequestDetails(request.getId(), request.getMeasureId(), request.getRecipientType(),
            request.getNote().getValue(), request.getStatus(), request.getCreatedAt(), request.getRejectionReason());
    }
}
