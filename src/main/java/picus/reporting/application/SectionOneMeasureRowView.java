package picus.reporting.application;

import java.util.Map;
import java.util.UUID;
import picus.reporting.domain.SectionOneCategory;

/**
 * Riga della matrice di Sezione 1 (una misura di sostegno con i conteggi per categoria).
 *
 * @param measureId identificativo della misura
 * @param measureName nome della misura
 * @param countsByCategory conteggio per ciascuna categoria di Sezione 1
 */
public record SectionOneMeasureRowView(
        UUID measureId,
        String measureName,
        Map<SectionOneCategory, Long> countsByCategory) {
}
