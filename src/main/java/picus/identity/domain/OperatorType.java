package picus.identity.domain;

/**
 * Tipologia di un Operatore pagato dal Banco: interno o esterno sul territorio
 * ({@code docs/requirements/01-contesto-e-stakeholder.md}).
 */
public enum OperatorType {
    INTERNO("Interno"),
    ESTERNO("Esterno sul territorio");

    private final String label;

    OperatorType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
