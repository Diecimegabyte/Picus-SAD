package picus.organizations.application;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.audit.api.AuditEventRecorder;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditTargetType;
import picus.organizations.api.OptActorContextProvider;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationChangeProposal;
import picus.organizations.domain.OrganizationChangeProposalRepository;
import picus.organizations.domain.OrganizationKind;
import picus.organizations.domain.OrganizationRepository;
import picus.organizations.domain.ProposalStatus;

/**
 * Casi d'uso per la proposta di modifica anagrafica da parte dell'OPT e la successiva
 * approvazione o rifiuto da parte del Banco o dell'Amministratore Account (US-34).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OptChangeProposalService {

    private final OrganizationRepository organizations;
    private final OrganizationChangeProposalRepository proposals;
    private final OptActorContextProvider actorContext;
    private final AuditEventRecorder auditEvents;

    /**
     * Restituisce l'anagrafica dell'OPT corrente e l'eventuale proposta in attesa (Criteri 1 e 2).
     */
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('OPERATORE_OPT')")
    public OptProfileView currentOptProfile() {
        Organization org = requireCurrentOptOrganization();
        Optional<OrganizationChangeProposalView> pending = proposals
                .findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(org.getId(), ProposalStatus.IN_ATTESA)
                .map(p -> toView(p, org));
        Optional<OrganizationChangeProposalView> lastReviewed = proposals
                .findFirstByOrganizationIdAndStatusNotOrderByReviewedAtDesc(org.getId(), ProposalStatus.IN_ATTESA)
                .map(p -> toView(p, org));
        return new OptProfileView(
                org.getId(),
                org.getName(),
                org.getMunicipality(),
                org.getAddress(),
                org.getTaxCode(),
                org.getContactPerson(),
                org.getContacts(),
                org.getCategory(),
                org.getUpdatedBy(),
                org.getUpdatedAt(),
                pending,
                lastReviewed);
    }

    /**
     * Crea una proposta di modifica per indirizzo, referente e contatti dell'OPT autenticata (Criteri 1, 2, 5).
     */
    @Transactional
    @PreAuthorize("hasRole('OPERATORE_OPT')")
    public UUID proposeUpdate(String address, String contactPerson, String contacts) {
        Organization org = requireCurrentOptOrganization();
        return submitProposal(org, address, contactPerson, contacts);
    }

    /**
     * Variante con identificativo esplicito dell'OPT: rifiuta con {@link AccessDeniedException}
     * qualsiasi tentativo di proporre modifiche per un'altra OPT (Criterio 5).
     */
    @Transactional
    @PreAuthorize("hasRole('OPERATORE_OPT')")
    public UUID proposeUpdateFor(UUID targetOrganizationId, String address, String contactPerson, String contacts) {
        Organization org = requireCurrentOptOrganization();
        if (!Objects.equals(org.getId(), targetOrganizationId)) {
            throw new AccessDeniedException("Non puoi proporre modifiche per un'altra organizzazione.");
        }
        return submitProposal(org, address, contactPerson, contacts);
    }

    private UUID submitProposal(Organization org, String address, String contactPerson, String contacts) {
        if (proposals.findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(org.getId(), ProposalStatus.IN_ATTESA).isPresent()) {
            throw new IllegalArgumentException("Hai già una proposta di modifica in attesa di approvazione.");
        }
        String username = currentAuthentication().getName();
        UUID accountId = actorContext.currentAccountId().orElseGet(org::getId);
        OrganizationChangeProposal proposal = OrganizationChangeProposal.create(
                org,
                address,
                contactPerson,
                contacts,
                username,
                accountId,
                Instant.now());
        proposals.save(proposal);
        log.info("Proposta di modifica anagrafica {} creata per OPT {}", proposal.getId(), org.getId());
        return proposal.getId();
    }

    /** Elenco delle proposte in attesa per Banco e Amministratore Account. */
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('OPERATORE_BANCO', 'AMMINISTRATORE_ACCOUNT')")
    public List<OrganizationChangeProposalView> pendingProposals() {
        return proposals.findAllByStatusOrderByRequestedAtAsc(ProposalStatus.IN_ATTESA).stream()
                .map(this::toViewWithOrganization)
                .toList();
    }

    /** Conteggio delle proposte in attesa (per badge di menu e indicatori). */
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('OPERATORE_BANCO', 'AMMINISTRATORE_ACCOUNT')")
    public long countPendingProposals() {
        return proposals.countByStatus(ProposalStatus.IN_ATTESA);
    }

    /** Proposta in attesa associata a una specifica OPT, se presente. */
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('OPERATORE_BANCO', 'AMMINISTRATORE_ACCOUNT')")
    public Optional<OrganizationChangeProposalView> pendingProposalForOrganization(UUID organizationId) {
        Organization org = requireOpt(organizationId);
        return proposals.findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(organizationId, ProposalStatus.IN_ATTESA)
                .map(p -> toView(p, org));
    }

    /** Dettaglio della singola proposta per il confronto prima/dopo (Criterio 3). */
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('OPERATORE_BANCO', 'AMMINISTRATORE_ACCOUNT')")
    public OrganizationChangeProposalView proposalDetails(UUID proposalId) {
        OrganizationChangeProposal proposal = findProposal(proposalId);
        return toViewWithOrganization(proposal);
    }

    /**
     * Approva la proposta, aggiorna l'anagrafica dell'OPT e registra l'audit (Criteri 2, 3, 4).
     */
    @Transactional
    @PreAuthorize("hasAnyRole('OPERATORE_BANCO', 'AMMINISTRATORE_ACCOUNT')")
    public void approve(UUID proposalId) {
        Authentication auth = currentAuthentication();
        String reviewer = auth.getName();
        OrganizationChangeProposal proposal = findProposal(proposalId);
        Organization org = requireOpt(proposal.getOrganizationId());
        Instant now = Instant.now();

        proposal.approve(reviewer, now);
        org.updateSelfServiceDetails(
                proposal.getProposedAddress(),
                proposal.getProposedContactPerson(),
                proposal.getProposedContacts(),
                reviewer,
                now);

        organizations.save(org);
        proposals.save(proposal);

        AuditEventType eventType = hasRole(auth, "ROLE_AMMINISTRATORE_ACCOUNT")
                ? AuditEventType.OPT_MODIFICA_APPROVATA_ADMIN
                : AuditEventType.OPT_MODIFICA_APPROVATA;
        String summary = org.getName() + " — campi aggiornati: " + String.join(", ", proposal.changedFieldNames());
        auditEvents.recordAt(eventType, reviewer, now, AuditTargetType.OPT, org.getId().toString(), summary);
        log.info("Proposta anagrafica {} approvata per OPT {}", proposalId, org.getId());
    }

    /**
     * Rifiuta la proposta con motivazione obbligatoria lasciando invariata l'anagrafica (Criteri 2, 3, 4).
     */
    @Transactional
    @PreAuthorize("hasAnyRole('OPERATORE_BANCO', 'AMMINISTRATORE_ACCOUNT')")
    public void reject(UUID proposalId, String reason) {
        Authentication auth = currentAuthentication();
        String reviewer = auth.getName();
        OrganizationChangeProposal proposal = findProposal(proposalId);
        Organization org = requireOpt(proposal.getOrganizationId());
        Instant now = Instant.now();

        proposal.reject(reviewer, now, reason);
        proposals.save(proposal);

        AuditEventType eventType = hasRole(auth, "ROLE_AMMINISTRATORE_ACCOUNT")
                ? AuditEventType.OPT_MODIFICA_RIFIUTATA_ADMIN
                : AuditEventType.OPT_MODIFICA_RIFIUTATA;
        String summary = org.getName() + " — modifica rifiutata (" + String.join(", ", proposal.changedFieldNames()) + ")";
        auditEvents.recordAt(eventType, reviewer, now, AuditTargetType.OPT, org.getId().toString(), summary);
        log.info("Proposta anagrafica {} rifiutata per OPT {}", proposalId, org.getId());
    }

    private Organization requireCurrentOptOrganization() {
        UUID orgId = actorContext.currentOptOrganizationId()
                .orElseThrow(() -> new AccessDeniedException(
                        "Operazione riservata a un account OPT associato a un'organizzazione."));
        return requireOpt(orgId);
    }

    private Organization requireOpt(UUID organizationId) {
        return organizations.findById(organizationId)
                .filter(org -> org.getType() == OrganizationKind.OPT)
                .orElseThrow(OrganizationNotFoundException::new);
    }

    private OrganizationChangeProposal findProposal(UUID proposalId) {
        return proposals.findById(proposalId)
                .orElseThrow(() -> new IllegalArgumentException("Proposta di modifica non trovata."));
    }

    private static Authentication currentAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new AuthenticationCredentialsNotFoundException("Nessun utente autenticato");
        }
        return authentication;
    }

    private static boolean hasRole(Authentication auth, String role) {
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role::equals);
    }

    private OrganizationChangeProposalView toViewWithOrganization(OrganizationChangeProposal proposal) {
        Organization org = requireOpt(proposal.getOrganizationId());
        return toView(proposal, org);
    }

    private static OrganizationChangeProposalView toView(OrganizationChangeProposal p, Organization org) {
        boolean pending = p.getStatus() == ProposalStatus.IN_ATTESA;
        String currentAddress = pending ? org.getAddress() : p.getPreviousAddress();
        String currentContactPerson = pending ? org.getContactPerson() : p.getPreviousContactPerson();
        String currentContacts = pending ? org.getContacts() : p.getPreviousContacts();
        return new OrganizationChangeProposalView(
                p.getId(),
                org.getId(),
                org.getName(),
                org.getMunicipality(),
                org.getTaxCode(),
                p.getStatus(),
                currentAddress,
                p.getProposedAddress(),
                !Objects.equals(currentAddress, p.getProposedAddress()),
                currentContactPerson,
                p.getProposedContactPerson(),
                !Objects.equals(currentContactPerson, p.getProposedContactPerson()),
                currentContacts,
                p.getProposedContacts(),
                !Objects.equals(currentContacts, p.getProposedContacts()),
                p.changedFieldNames(),
                p.getRequestedBy(),
                p.getRequestedAt(),
                p.getReviewedBy(),
                p.getReviewedAt(),
                p.getRejectionReason());
    }
}