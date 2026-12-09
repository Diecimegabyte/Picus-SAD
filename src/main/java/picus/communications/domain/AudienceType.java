package picus.communications.domain;

/**
 * A chi il Banco manda una comunicazione (ADR-010 §2).
 *
 * <p>È la scelta fatta nel form di invio. I destinatari effettivi li calcola un solo componente,
 * {@code RecipientResolver}. Le esclusioni puntuali (US-24 AC 3) valgono per tutte le OPT, tutti gli operatori
 * e i gruppi; con {@link #OPERATORI_SCELTI} e {@link #OPT_SCELTE} il Banco spunta invece chi deve riceverla
 * (US-18 AC 2, promemoria delle proposte di US-29).
 */
public enum AudienceType {
    TUTTE_LE_OPT("Tutte le OPT"),
    TUTTI_GLI_OPERATORI("Tutti gli operatori pagati dal Banco"),
    GRUPPO("Un gruppo di destinatari"),
    OPERATORI_SCELTI("Operatori scelti uno per uno"),
    OPT_SCELTE("OPT scelte una per una");

    private final String label;

    AudienceType(String label) {
        this.label = label;
    }

    /**
     * Etichetta mostrata nel form di invio.
     *
     * @return testo in italiano
     */
    public String label() {
        return label;
    }
}
