package picus.catalog.application;

import java.time.Instant;
import java.util.UUID;
import picus.catalog.domain.Measure;

/** Vista di una misura per le pagine di gestione del Banco, con stato e ultima modifica. */
public record MeasureManagementView(
        UUID id,
        String name,
        String description,
        String typology,
        boolean active,
        Instant lastModifiedAt,
        String lastModifiedBy) {

    static MeasureManagementView from(Measure measure) {
        return new MeasureManagementView(
            measure.getId(),
            measure.getName(),
            measure.getDescription(),
            measure.getTypology(),
            measure.isActive(),
            measure.getLastModifiedAt(),
            measure.getLastModifiedBy());
    }
}
