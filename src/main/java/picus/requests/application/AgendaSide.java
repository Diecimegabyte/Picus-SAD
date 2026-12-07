package picus.requests.application;

/** Da che parte sta l'utente in un appuntamento dell'agenda (US-39): una OPT può essere entrambe. */
public enum AgendaSide {
    /** L'utente (o la sua OPT) eroga la misura: l'altra parte è l'OPT richiedente. */
    EROGO("Lo eroghi tu", "OPT richiedente"),
    /** La sua OPT ha chiesto la misura: l'altra parte è l'erogatore. */
    RICHIESTO("Richiesto dalla tua OPT", "Erogatore");

    private final String label;
    private final String counterpartLabel;

    AgendaSide(String label, String counterpartLabel) {
        this.label = label;
        this.counterpartLabel = counterpartLabel;
    }

    public String getLabel() { return label; }

    /** Come si chiama l'altra parte nella riga dell'agenda. */
    public String getCounterpartLabel() { return counterpartLabel; }
}
