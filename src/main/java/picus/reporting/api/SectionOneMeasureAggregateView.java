package picus.reporting.api;

import java.util.List;
import java.util.UUID;

/**
 * Totali aggregati di Sezione 1 per una singola misura di sostegno nel trimestre (US-21, US-17).
 *
 * @param measureId identificativo della misura
 * @param measureName nome della misura
 * @param categoryTotals conteggi per ciascuna categoria della Sezione 1
 */
public record SectionOneMeasureAggregateView(
        UUID measureId,
        String measureName,
        List<SectionOneCategoryCountView> categoryTotals) {
}
