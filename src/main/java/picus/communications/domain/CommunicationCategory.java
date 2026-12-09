package picus.communications.domain;

public enum CommunicationCategory {
    INSTITUTIONAL("Comunicazione Istituzionale"),
    QUARTERLY_REPORT_REMINDER("Promemoria Scadenza Scheda Trimestrale"),
    /** Promemoria al candidato per una proposta che attende risposta (US-29). */
    PROPOSAL_REMINDER("Promemoria Proposta in Attesa");

    private final String label;

    CommunicationCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}