package picus.organizations.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationRepository;

/**
 * Adattatore Spring Data JPA per la persistenza delle organizzazioni.
 */
public interface SpringDataOrganizationRepository
        extends JpaRepository<Organization, UUID>, OrganizationRepository {
}