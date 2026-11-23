package picus.organizations.api;

/**
 * Provincia della Campania.
 *
 * @param code codice ISTAT della provincia
 * @param name nome della provincia
 * @param acronym sigla della provincia
 * @param viewBox viewBox SVG della mappa della provincia
 */
public record Province(String code, String name, String acronym, String viewBox) {
}
