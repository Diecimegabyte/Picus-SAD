package picus.communications.domain;

public enum CommunicationCategory {
    INSTITUTIONAL("Comunicazione Istituzionale"),
    QUARTERLY_REPORT_REMINDER("Promemoria Scadenza Scheda Trimestrale");

    private final String label;

    CommunicationCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}