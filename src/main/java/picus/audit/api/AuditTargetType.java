package picus.audit.api;

/**
 * Tipologia dell'oggetto interessato dall'evento di audit.
 */
public enum AuditTargetType {

    PRATICA("Pratica"),
    ACCOUNT("Account"),
    OPT("OPT");

    private final String label;

    AuditTargetType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}