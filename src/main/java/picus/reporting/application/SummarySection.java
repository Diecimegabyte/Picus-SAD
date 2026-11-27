package picus.reporting.application;

import java.util.Arrays;
import java.util.Optional;

/**
 * Sezioni del riepilogo trimestrale esportabili in CSV per il portale ministeriale (US-17).
 *
 * @see QuarterlySummaryCsv
 */
public enum SummarySection {

    OPERATORI("operatori"),
    OPT("opt"),
    SEZIONE_1("sezione-1");

    private final String slug;

    SummarySection(String slug) {
        this.slug = slug;
    }

    /**
     * @return identificativo della sezione usato negli URL e nei nomi dei file
     */
    public String slug() {
        return slug;
    }

    /**
     * @param slug identificativo della sezione
     * @return la sezione con quello slug, oppure vuoto se non esiste
     */
    public static Optional<SummarySection> fromSlug(String slug) {
        return Arrays.stream(values()).filter(section -> section.slug.equals(slug)).findFirst();
    }
}
