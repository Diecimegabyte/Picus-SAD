package picus.communications.domain;

public enum RecipientGroupType {
    ALL_OPTS("Tutte le OPT"),
    ALL_OPERATORS("Tutti gli operatori del Banco"),
    SPECIFIC_OPTS("OPT selezionate");

    private final String label;

    RecipientGroupType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}