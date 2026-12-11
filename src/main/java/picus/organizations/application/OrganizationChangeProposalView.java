package picus.organizations.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import picus.organizations.domain.ProposalStatus;

/**
 * Vista di confronto tra valori attuali e valori proposti per una proposta di modifica OPT (US-34).
 */
public record OrganizationChangeProposalView(
        UUID id,
        UUID organizationId,
        String organizationName,
        String municipality,
        String taxCode,
        ProposalStatus status,
        String currentAddress,
        String proposedAddress,
        boolean addressChanged,
        String currentContactPerson,
        String proposedContactPerson,
        boolean contactPersonChanged,
        String currentContacts,
        String proposedContacts,
        boolean contactsChanged,
        List<String> changedFieldNames,
        String requestedBy,
        Instant requestedAt,
        String reviewedBy,
        Instant reviewedAt,
        String rejectionReason) {
}