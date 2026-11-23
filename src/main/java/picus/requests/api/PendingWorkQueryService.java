package picus.requests.api;

/**
 * Contratto del modulo {@code requests}: conteggi del lavoro in attesa per il menu dell'area.
 *
 * <p>Implementato dal livello {@code application} di {@code requests}.
 */
public interface PendingWorkQueryService {

    /**
     * Conta il lavoro in attesa dell'utente autenticato.
     *
     * <p>Restituisce i conteggi del suo ruolo e zero per i ruoli che non lo riguardano. Non lancia eccezioni
     * per un utente autenticato di qualunque ruolo. Non restituisce mai {@code null}.
     *
     * @return il lavoro in attesa dell'utente corrente
     */
    PendingWork forCurrentUser();
}
