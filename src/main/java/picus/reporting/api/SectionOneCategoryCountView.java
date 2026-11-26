package picus.reporting.api;

/**
 * Totale aggregato per una categoria di Sezione 1 su un trimestre e una misura (US-21, US-17).
 *
 * @param categoryCode codice canonico della categoria
 * @param categoryLabel etichetta leggibile della categoria
 * @param peopleCount numero totale di persone dichiarate nelle consegne inviate
 */
public record SectionOneCategoryCountView(String categoryCode, String categoryLabel, long peopleCount) {
}
