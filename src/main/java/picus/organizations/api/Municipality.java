package picus.organizations.api;

/**
 * Comune della Campania.
 *
 * @param code codice ISTAT a sei cifre
 * @param name nome del comune
 * @param provinceCode codice ISTAT della provincia
 * @param provinceAcronym sigla della provincia
 */
public record Municipality(String code, String name, String provinceCode, String provinceAcronym) {
}
