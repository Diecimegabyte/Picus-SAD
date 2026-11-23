package picus.communications.domain;

/**
 * A chi il Banco manda una comunicazione (ADR-010 §2).
 *
 * <p>È la scelta fatta nel form di invio. I destinatari effettivi li calcola un solo componente,
 * {@code RecipientResolver}, e le esclusioni puntuali (US-24 AC 3) valgono per tutti e tre i tipi.
 */
public enum AudienceType {
    TUTTE_LE_OPT("Tutte le OPT"),
    TUTTI_GLI_OPERATORI("Tutti gli operatori pagati dal Banco"),
    GRUPPO("Un gruppo di destinatari");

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
