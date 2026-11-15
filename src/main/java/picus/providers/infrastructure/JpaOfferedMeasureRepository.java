package picus.providers.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import picus.providers.domain.OfferedMeasure;
import picus.providers.domain.OfferedMeasureRepository;

/**
 * Adattatore JPA per la persistenza delle misure erogate dalle OPT (US-05).
 */
public interface JpaOfferedMeasureRepository
        extends JpaRepository<OfferedMeasure, UUID>, OfferedMeasureRepository {

    @Override
    Optional<OfferedMeasure> findByOrganizationIdAndMeasureId(UUID organizationId, UUID measureId);

    @Override
    List<OfferedMeasure> findByOrganizationId(UUID organizationId);

    @Override
    @Query("select o from OfferedMeasure o order by o.organizationId, o.measureId")
    List<OfferedMeasure> findAllForBanco();

    @Override
    List<OfferedMeasure> findByMeasureId(UUID measureId);

    @Override
    void deleteByOrganizationIdAndMeasureId(UUID organizationId, UUID measureId);
}
