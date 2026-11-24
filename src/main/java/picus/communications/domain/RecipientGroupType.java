package picus.communications.domain;

/**
 * Come è salvato oggi chi riceve una comunicazione (US-12a).
 *
 * <p><strong>Transitorio:</strong> ADR-010 §1 lo sostituisce con lo snapshot dei destinatari
 * ({@code communication_recipients}) al passo 2. Fino ad allora {@code RecipientResolver} traduce la
 * scelta del Banco ({@link AudienceType}) in uno di questi valori: i tipi «selezionati» portano con sé
 * gli identificativi risolti all'invio.
 */
public enum RecipientGroupType {
    ALL_OPTS("Tutte le OPT"),
    ALL_OPERATORS("Tutti gli operatori del Banco"),
    SPECIFIC_OPTS("OPT selezionate"),
    SPECIFIC_OPERATORS("Operatori selezionati");

    private final String label;

    RecipientGroupType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
