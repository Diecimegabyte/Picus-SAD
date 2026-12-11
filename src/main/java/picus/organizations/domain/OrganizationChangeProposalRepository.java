package picus.organizations.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto di persistenza delle proposte di modifica anagrafica delle OPT (US-34).
 */
public interface OrganizationChangeProposalRepository {

    OrganizationChangeProposal save(OrganizationChangeProposal proposal);

    OrganizationChangeProposal saveAndFlush(OrganizationChangeProposal proposal);

    Optional<OrganizationChangeProposal> findById(UUID id);

    Optional<OrganizationChangeProposal> findFirstByOrganizationIdAndStatusOrderByRequestedAtDesc(
            UUID organizationId, ProposalStatus status);

    Optional<OrganizationChangeProposal> findFirstByOrganizationIdAndStatusNotOrderByReviewedAtDesc(
            UUID organizationId, ProposalStatus status);

    List<OrganizationChangeProposal> findAllByStatusOrderByRequestedAtAsc(ProposalStatus status);

    long countByStatus(ProposalStatus status);

    List<OrganizationChangeProposal> findAllByRequestedByAccountId(UUID accountId);
}