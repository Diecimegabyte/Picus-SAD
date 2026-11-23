package picus.communications.api;

/**
 * Tipologia di destinatari di un gruppo di recapito (US-24, AC 1).
 */
public enum RecipientGroupType {
    OPT("Organizzazioni Partner Territoriali (OPT)"),
    OPERATORE("Operatori pagati dal Banco");

    private final String label;

    RecipientGroupType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
