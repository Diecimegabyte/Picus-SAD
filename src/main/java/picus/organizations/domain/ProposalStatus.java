package picus.organizations.domain;

/**
 * Stato di una proposta di modifica dell'anagrafica OPT (US-34).
 */
public enum ProposalStatus {
    IN_ATTESA("In attesa"),
    APPROVATA("Approvata"),
    RIFIUTATA("Rifiutata");

    private final String label;

    ProposalStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}