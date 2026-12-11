package picus.organizations.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationRepository;

/**
 * Adattatore Spring Data JPA per la persistenza delle organizzazioni.
 */
public interface SpringDataOrganizationRepository
        extends JpaRepository<Organization, UUID>, OrganizationRepository {

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Organization o where o.id = :id")
    Optional<Organization> findByIdForUpdate(@Param("id") UUID id);
}