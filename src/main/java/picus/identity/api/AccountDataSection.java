package picus.identity.api;

import java.util.List;

/**
 * Sezione tematica di dati personali esportati per un account (artt. 15 e 20 GDPR, #175).
 */
public record AccountDataSection(String section, List<Entry> entries) {

    /**
     * Singola riga esportata, composta da coppie chiave-valore.
     */
    public record Entry(List<Field> fields) {
    }

    /**
     * Singolo campo chiave-valore di una riga esportata.
     */
    public record Field(String key, String value) {
    }
}