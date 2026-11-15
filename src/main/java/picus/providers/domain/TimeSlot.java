package picus.providers.domain;

import lombok.Getter;

/**
 * Fasce orarie settimanali per la capacità di erogazione (US-05, OQ-07).
 */
@Getter
public enum TimeSlot {

    /** Fascia mattutina (indicativamente 8:00–13:00). */
    MATTINA("Mattina (8:00–13:00)"),

    /** Fascia pomeridiana (indicativamente 14:00–18:00). */
    POMERIGGIO("Pomeriggio (14:00–18:00)");

    private final String label;

    TimeSlot(String label) {
        this.label = label;
    }
}
