package picus.requests.api;

/**
 * Lavoro in attesa dell'utente corrente, da mostrare come contatore nel menu dell'area.
 *
 * @param submittedInQueue richieste Inviate in coda al Banco (per il Banco)
 * @param pendingProposals proposte aperte verso gli erogatori che l'utente risponde (per OPT e operatore pagato dal Banco)
 * @param unseenOutcomes esiti non ancora visti dall'OPT (per l'OPT)
 */
public record PendingWork(long submittedInQueue, long pendingProposals, long unseenOutcomes) {

    /**
     * Nessun lavoro in attesa.
     *
     * @return il conteggio con tutti i valori a zero
     */
    public static PendingWork none() {
        return new PendingWork(0, 0, 0);
    }
}
