package picus.requests.domain;

/** Come si svolge l'appuntamento (PDF 01, §5.3): in presenza con luogo e referente, a distanza con un collegamento. */
public enum AppointmentMode {
    IN_PRESENZA("In presenza"), A_DISTANZA("A distanza");

    private final String label;

    AppointmentMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
