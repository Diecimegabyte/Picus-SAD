package picus.organizations.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto di persistenza delle organizzazioni.
 * Il repository appartiene al modulo organizations.
 */
public interface OrganizationRepository {

    Optional<Organization> findById(UUID id);

    boolean existsById(UUID id);

    boolean existsByTaxCodeAndType(String taxCode, OrganizationKind type);

    List<Organization> findAllByType(OrganizationKind type);

    Organization save(Organization organization);
}