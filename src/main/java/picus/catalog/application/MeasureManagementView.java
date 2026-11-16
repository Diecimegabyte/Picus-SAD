package picus.catalog.application;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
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

    private static final DateTimeFormatter LAST_MODIFIED_FORMAT =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Europe/Rome"));

    /**
     * Data e ora dell'ultima modifica, nel fuso di Roma e al minuto (per esempio {@code 10/11/2026 09:05}).
     *
     * @return l'etichetta da mostrare, o una stringa vuota se la modifica non è registrata
     */
    public String lastModifiedLabel() {
        return lastModifiedAt == null ? "" : LAST_MODIFIED_FORMAT.format(lastModifiedAt);
    }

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
