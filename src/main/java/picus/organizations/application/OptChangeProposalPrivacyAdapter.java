package picus.organizations.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.organizations.api.OptProposalPrivacyEntry;
import picus.organizations.api.OptProposalPrivacyEntry.Field;
import picus.organizations.api.OptProposalPrivacyService;
import picus.organizations.domain.OrganizationChangeProposal;
import picus.organizations.domain.OrganizationChangeProposalRepository;

/**
 * Implementazione applicativa dell'export e dell'anonimizzazione GDPR delle proposte di modifica OPT (#175).
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('AMMINISTRATORE_ACCOUNT')")
class OptChangeProposalPrivacyAdapter implements OptProposalPrivacyService {

    private final OrganizationChangeProposalRepository proposals;

    @Override
    @Transactional(readOnly = true)
    public List<OptProposalPrivacyEntry> findProposalsByRequesterAccount(UUID accountId) {
        Objects.requireNonNull(accountId, "Identificativo account obbligatorio");
        return proposals.findAllByRequestedByAccountId(accountId).stream()
                .map(OptChangeProposalPrivacyAdapter::toEntry)
                .toList();
    }

    @Override
    @Transactional
    public void anonymizeProposalsByRequesterAccount(UUID accountId) {
        Objects.requireNonNull(accountId, "Identificativo account obbligatorio");
        List<OrganizationChangeProposal> accountProposals = proposals.findAllByRequestedByAccountId(accountId);
        for (OrganizationChangeProposal proposal : accountProposals) {
            proposal.anonymizeRequester();
            proposals.save(proposal);
        }
    }

    private static OptProposalPrivacyEntry toEntry(OrganizationChangeProposal p) {
        List<Field> fields = new ArrayList<>();
        fields.add(new Field("id", p.getId().toString()));
        fields.add(new Field("organizationId", p.getOrganizationId().toString()));
        fields.add(new Field("status", p.getStatus().name()));
        fields.add(new Field("previousAddress", p.getPreviousAddress()));
        fields.add(new Field("proposedAddress", p.getProposedAddress()));
        fields.add(new Field("previousContactPerson", p.getPreviousContactPerson()));
        fields.add(new Field("proposedContactPerson", p.getProposedContactPerson()));
        if (p.getPreviousContacts() != null) {
            fields.add(new Field("previousContacts", p.getPreviousContacts()));
        }
        if (p.getProposedContacts() != null) {
            fields.add(new Field("proposedContacts", p.getProposedContacts()));
        }
        fields.add(new Field("requestedBy", p.getRequestedBy()));
        fields.add(new Field("requestedAt", p.getRequestedAt().toString()));
        if (p.getReviewedBy() != null) {
            fields.add(new Field("reviewedBy", p.getReviewedBy()));
        }
        if (p.getReviewedAt() != null) {
            fields.add(new Field("reviewedAt", p.getReviewedAt().toString()));
        }
        if (p.getRejectionReason() != null) {
            fields.add(new Field("rejectionReason", p.getRejectionReason()));
        }
        return new OptProposalPrivacyEntry(List.copyOf(fields));
    }
}