package picus.communications.application;

/**
 * Stato di lettura di una comunicazione per il Banco (US-14, QS-09). La percentuale conta solo le
 * <strong>conferme</strong>: l'apertura è un'informazione in più, non una prova di lettura (ADR-010 §1).
 *
 * @param recipients destinatari fissati all'invio
 * @param opened destinatari che l'hanno aperta almeno una volta
 * @param confirmed destinatari che hanno confermato la lettura
 */
public record ReadingStats(int recipients, int opened, int confirmed) {

    /** Nessun destinatario: capita solo per le comunicazioni salvate prima dello snapshot di US-12d. */
    public static final ReadingStats NONE = new ReadingStats(0, 0, 0);

    /**
     * Percentuale di conferme, arrotondata per difetto: 100% compare solo quando hanno confermato tutti.
     *
     * @return da 0 a 100; 0 senza destinatari
     */
    public int confirmedPercent() {
        return recipients == 0 ? 0 : confirmed * 100 / recipients;
    }

    /**
     * Destinatari che non hanno ancora confermato la lettura.
     *
     * @return destinatari meno conferme
     */
    public int missing() {
        return recipients - confirmed;
    }
}
