package picus.organizations.application;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Vista della pagina "La mia anagrafica" nell'area OPT (US-34, Criteri 1 e 2).
 */
public record OptProfileView(
        UUID id,
        String name,
        String municipality,
        String address,
        String taxCode,
        String contactPerson,
        String contacts,
        String category,
        String updatedBy,
        Instant updatedAt,
        Optional<OrganizationChangeProposalView> pendingProposal,
        Optional<OrganizationChangeProposalView> lastReviewedProposal) {
}