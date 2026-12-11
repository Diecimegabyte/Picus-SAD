package picus.organizations.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import picus.organizations.domain.OrganizationChangeProposal;
import picus.organizations.domain.OrganizationChangeProposalRepository;

/**
 * Adattatore Spring Data JPA per la persistenza delle proposte di modifica anagrafica OPT (US-34).
 */
public interface SpringDataOrganizationChangeProposalRepository
        extends JpaRepository<OrganizationChangeProposal, UUID>, OrganizationChangeProposalRepository {
}