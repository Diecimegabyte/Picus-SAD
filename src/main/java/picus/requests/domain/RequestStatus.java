package picus.requests.domain;

/** Stati del ciclo di vita della richiesta (proposta del PO, US-11). */
public enum RequestStatus {
    INVIATA("Inviata"), IN_LAVORAZIONE("In lavorazione"), ACCETTATA("Accettata"), RIFIUTATA("Rifiutata");

    private final String label;

    RequestStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
