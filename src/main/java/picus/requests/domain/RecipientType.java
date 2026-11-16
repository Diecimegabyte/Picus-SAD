package picus.requests.domain;

/** Destinatario non identificativo della misura di sostegno. */
public enum RecipientType {
    SINGOLO("Singolo"), NUCLEO("Nucleo familiare");

    private final String label;

    RecipientType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
