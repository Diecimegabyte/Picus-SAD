package picus.communications.api;

/**
 * Modalità di composizione di un gruppo di destinatari (US-24, AC 2).
 */
public enum GroupCompositionType {
    TIPOLOGIA("Per tipologia"),
    MANUALE("A mano");

    private final String label;

    GroupCompositionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
