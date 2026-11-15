package picus.catalog.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import picus.catalog.domain.Measure;
import picus.catalog.domain.MeasureRepository;

/**
 * Implementazione JPA del repository del catalogo misure, gestita da Spring Data.
 */
public interface JpaMeasureRepository extends JpaRepository<Measure, UUID>, MeasureRepository {

    /**
     * Elenca tutte le misure contrassegnate come attive, ordinate per nome.
     *
     * @return lista delle misure attive
     */
    @Override
    @Query("select m from Measure m where m.active = true order by m.name")
    List<Measure> findAllActive();
}
