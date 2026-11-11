package it.unina.picus.identity.api;

/**
 * Contratto del modulo {@code identity}: consultazione dell'utente corrente.
 *
 * <p>Implementato dal livello {@code application} di {@code identity}. Nell'MVP lo usa il modulo
 * {@code requests} (Proposta) per sapere chi sta agendo e a quale organizzazione appartiene.
 */
public interface IdentityQueryService {

    /**
     * Restituisce l'utente autenticato per la richiesta corrente, con ruolo e organizzazione.
     *
     * <p>Non restituisce mai {@code null}. Il comportamento quando non c'è un utente autenticato
     * (eccezione o accesso negato) non è ancora fissato: spetta alle storie US-02 e US-03 e va
     * validato con il gruppo.
     *
     * @return l'utente corrente
     */
    CurrentUser currentUser();
}
