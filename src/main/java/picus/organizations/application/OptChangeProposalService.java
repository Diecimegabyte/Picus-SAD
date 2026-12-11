package picus.organizations.application;

import jakarta.persistence.OptimisticLockException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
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

    private static final int AUDIT_TARGET_LABEL_MAX_LENGTH = 255;

    private static final String CONCURRENT_DECISION_MESSAGE =
            "La proposta è già stata valutata da un altro revisore.";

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
        UUID accountId = requireActiveAccountLocked();
        Organization org = requireCurrentOptOrganizationForUpdate();
        return submitProposal(org, accountId, address, contactPerson, contacts);
    }

    /**
     * Variante con identificativo esplicito dell'OPT: rifiuta con {@link AccessDeniedException}
     * qualsiasi tentativo di proporre modifiche per un'altra OPT (Criterio 5).
     */
    @Transactional
    @PreAuthorize("hasRole('OPERATORE_OPT')")
    public UUID proposeUpdateFor(UUID targetOrganizationId, String address, String contactPerson, String contacts) {
        UUID accountId = requireActiveAccountLocked();
        Organization org = requireCurrentOptOrganizationForUpdate();
        if (!Objects.equals(org.getId(), targetOrganizationId)) {
            throw new AccessDeniedException("Non puoi proporre modifiche per un'altra organizzazione.");
        }
        return submitProposal(org, accountId, address, contactPerson, contacts);
    }

    private UUID submitProposal(Organization org, UUID accountId, String address, String contactPerson, String contacts) {
        if (proposals.findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(org.getId(), ProposalStatus.IN_ATTESA).isPresent()) {
            throw new IllegalArgumentException("Hai già una proposta di modifica in attesa di approvazione.");
        }
        String username = currentAuthentication().getName();
        OrganizationChangeProposal proposal = OrganizationChangeProposal.create(
                org,
                address,
                contactPerson,
                contacts,
                username,
                accountId,
                Instant.now());
        proposals.saveAndFlush(proposal);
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

    /** Dettaglio della singola proposta per il confronto prima/dopo (Criterio 3) e consultazione storico. */
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('OPERATORE_BANCO', 'AMMINISTRATORE_ACCOUNT')")
    public OrganizationChangeProposalView proposalDetails(UUID proposalId) {
        OrganizationChangeProposal proposal = findProposal(proposalId);
        return toViewWithOrganization(proposal);
    }

    /**
     * Approva la proposta applicando i soli campi modificati, verificando eventuali conflitti
     * sull'anagrafica e registrando nell'audit i campi effettivamente cambiati con riferimento alla proposta (Criteri 2, 3, 4).
     */
    @Transactional
    @PreAuthorize("hasAnyRole('OPERATORE_BANCO', 'AMMINISTRATORE_ACCOUNT')")
    public void approve(UUID proposalId) {
        Authentication auth = currentAuthentication();
        String reviewer = auth.getName();
        OrganizationChangeProposal proposal = findProposal(proposalId);
        Organization org = requireOptForUpdate(proposal.getOrganizationId());
        Instant now = Instant.now();

        verifyNoFieldConflicts(proposal, org);
        List<String> appliedFields = collectAppliedFieldNames(proposal, org);

        try {
            proposal.approve(reviewer, now);
            proposals.saveAndFlush(proposal);
        } catch (IllegalStateException e) {
            throw new ProposalConflictException(CONCURRENT_DECISION_MESSAGE, e);
        } catch (ObjectOptimisticLockingFailureException | OptimisticLockException e) {
            throw new ProposalConflictException(CONCURRENT_DECISION_MESSAGE, e);
        }

        org.applyApprovedProposal(
                proposal.isAddressChanged() ? proposal.getProposedAddress() : null,
                proposal.isContactPersonChanged() ? proposal.getProposedContactPerson() : null,
                proposal.isContactsChanged(),
                proposal.getProposedContacts(),
                reviewer,
                now);
        organizations.save(org);

        AuditEventType eventType = hasRole(auth, "ROLE_AMMINISTRATORE_ACCOUNT")
                ? AuditEventType.OPT_MODIFICA_APPROVATA_ADMIN
                : AuditEventType.OPT_MODIFICA_APPROVATA;
        String detailText = appliedFields.isEmpty()
                ? "nessuna variazione effettiva"
                : "campi aggiornati: " + String.join(", ", appliedFields);
        String summary = formatAuditTargetLabel(org.getName(), detailText, proposal.getId());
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

        try {
            proposal.reject(reviewer, now, reason);
            proposals.saveAndFlush(proposal);
        } catch (IllegalStateException e) {
            throw new ProposalConflictException(CONCURRENT_DECISION_MESSAGE, e);
        } catch (ObjectOptimisticLockingFailureException | OptimisticLockException e) {
            throw new ProposalConflictException(CONCURRENT_DECISION_MESSAGE, e);
        }

        AuditEventType eventType = hasRole(auth, "ROLE_AMMINISTRATORE_ACCOUNT")
                ? AuditEventType.OPT_MODIFICA_RIFIUTATA_ADMIN
                : AuditEventType.OPT_MODIFICA_RIFIUTATA;
        String detailText = "modifica rifiutata (" + String.join(", ", proposal.changedFieldNames()) + ")";
        String summary = formatAuditTargetLabel(org.getName(), detailText, proposal.getId());
        auditEvents.recordAt(eventType, reviewer, now, AuditTargetType.OPT, org.getId().toString(), summary);
        log.info("Proposta anagrafica {} rifiutata per OPT {}", proposalId, org.getId());
    }

    private UUID requireActiveAccountLocked() {
        UUID accountId = actorContext.currentAccountId()
                .orElseThrow(() -> new AccessDeniedException(
                        "Operazione riservata a un account operatore identificato."));
        if (!actorContext.lockAccountIfActive(accountId)) {
            throw new AccessDeniedException("L'account non è più attivo o è stato revocato.");
        }
        return accountId;
    }

    private static void verifyNoFieldConflicts(OrganizationChangeProposal proposal, Organization org) {
        List<String> conflicted = new ArrayList<>();
        if (proposal.isAddressChanged() && !Objects.equals(org.getAddress(), proposal.getPreviousAddress())) {
            conflicted.add("indirizzo");
        }
        if (proposal.isContactPersonChanged() && !Objects.equals(org.getContactPerson(), proposal.getPreviousContactPerson())) {
            conflicted.add("referente");
        }
        if (proposal.isContactsChanged() && !Objects.equals(org.getContacts(), proposal.getPreviousContacts())) {
            conflicted.add("contatti");
        }
        if (!conflicted.isEmpty()) {
            throw new ProposalConflictException(
                    "Impossibile approvare: i seguenti campi sono stati aggiornati nel frattempo sull'anagrafica: "
                            + String.join(", ", conflicted) + ".");
        }
    }

    private static List<String> collectAppliedFieldNames(OrganizationChangeProposal proposal, Organization org) {
        List<String> fields = new ArrayList<>();
        if (proposal.isAddressChanged() && !Objects.equals(org.getAddress(), proposal.getProposedAddress())) {
            fields.add("indirizzo");
        }
        if (proposal.isContactPersonChanged() && !Objects.equals(org.getContactPerson(), proposal.getProposedContactPerson())) {
            fields.add("referente");
        }
        if (proposal.isContactsChanged() && !Objects.equals(org.getContacts(), proposal.getProposedContacts())) {
            fields.add("contatti");
        }
        return List.copyOf(fields);
    }

    private static String formatAuditTargetLabel(String orgName, String detailText, UUID proposalId) {
        String suffix = " — " + detailText + " (proposta " + proposalId + ")";
        int maxOrgNameLength = Math.max(10, AUDIT_TARGET_LABEL_MAX_LENGTH - suffix.length());
        String safeOrgName = orgName.length() <= maxOrgNameLength
                ? orgName
                : orgName.substring(0, maxOrgNameLength - 3) + "...";
        return safeOrgName + suffix;
    }

    private Organization requireCurrentOptOrganization() {
        UUID orgId = actorContext.currentOptOrganizationId()
                .orElseThrow(() -> new AccessDeniedException(
                        "Operazione riservata a un account OPT associato a un'organizzazione."));
        return requireOpt(orgId);
    }

    private Organization requireCurrentOptOrganizationForUpdate() {
        UUID orgId = actorContext.currentOptOrganizationId()
                .orElseThrow(() -> new AccessDeniedException(
                        "Operazione riservata a un account OPT associato a un'organizzazione."));
        return requireOptForUpdate(orgId);
    }

    private Organization requireOpt(UUID organizationId) {
        return organizations.findById(organizationId)
                .filter(org -> org.getType() == OrganizationKind.OPT)
                .orElseThrow(OrganizationNotFoundException::new);
    }

    private Organization requireOptForUpdate(UUID organizationId) {
        return organizations.findByIdForUpdate(organizationId)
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
        String proposedAddress = pending && !p.isAddressChanged() ? org.getAddress() : p.getProposedAddress();
        String currentContactPerson = pending ? org.getContactPerson() : p.getPreviousContactPerson();
        String proposedContactPerson = pending && !p.isContactPersonChanged()
                ? org.getContactPerson()
                : p.getProposedContactPerson();
        String currentContacts = pending ? org.getContacts() : p.getPreviousContacts();
        String proposedContacts = pending && !p.isContactsChanged() ? org.getContacts() : p.getProposedContacts();
        return new OrganizationChangeProposalView(
                p.getId(),
                org.getId(),
                org.getName(),
                org.getMunicipality(),
                org.getTaxCode(),
                p.getStatus(),
                currentAddress,
                proposedAddress,
                pending ? p.isAddressChanged() : !Objects.equals(currentAddress, proposedAddress),
                currentContactPerson,
                proposedContactPerson,
                pending ? p.isContactPersonChanged() : !Objects.equals(currentContactPerson, proposedContactPerson),
                currentContacts,
                proposedContacts,
                pending ? p.isContactsChanged() : !Objects.equals(currentContacts, proposedContacts),
                p.changedFieldNames(),
                p.getRequestedBy(),
                p.getRequestedAt(),
                p.getReviewedBy(),
                p.getReviewedAt(),
                p.getRejectionReason());
    }
}