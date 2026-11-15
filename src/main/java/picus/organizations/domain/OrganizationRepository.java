package picus.organizations.domain;

import java.util.Optional;
import java.util.UUID;

/**
 * Contratto di persistenza delle organizzazioni.
 * Il repository appartiene al modulo organizations.
 */
public interface OrganizationRepository {

    Optional<Organization> findById(UUID id);

    boolean existsById(UUID id);

    Organization save(Organization organization);
}