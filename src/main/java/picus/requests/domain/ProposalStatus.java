package picus.requests.domain;

/** Esiti della singola proposta, distinti dai quattro stati della richiesta. */
public enum ProposalStatus {
    PENDING("In attesa"), ACCEPTED("Accettata"), REFUSED("Rifiutata dal candidato"),
    /** Proposta ancora aperta quando il Banco rifiuta definitivamente la richiesta. */
    CANCELLED("Chiusa con il rifiuto finale del Banco");

    private final String label;

    ProposalStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
