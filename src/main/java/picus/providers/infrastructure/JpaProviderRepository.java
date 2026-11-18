package picus.providers.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderRepository;

/** Adattatore JPA per erogatori e associazioni alle misure, senza SQL nativo. */
public interface JpaProviderRepository extends JpaRepository<Provider, UUID>, ProviderRepository {
    @Override
    @Query("select distinct p from Provider p join p.offeredMeasureIds offeredMeasureId "
        + "where offeredMeasureId = :measureId order by p.displayName, p.id")
    List<Provider> findOffering(@Param("measureId") UUID measureId);

    @Override
    List<Provider> findByOrganizationId(UUID organizationId);

    @Override
    List<Provider> findByAccountUserId(UUID accountUserId);
}
