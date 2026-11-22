package picus.identity.api;

import java.util.List;

/**
 * Contratto del modulo {@code identity}: consultazione dell'utente corrente e degli operatori.
 *
 * <p>Implementato dal livello {@code application} di {@code identity}.
 */
public interface IdentityQueryService {

    /**
     * Restituisce l'utente autenticato per la richiesta corrente, con ruolo e organizzazione.
     *
     * <p>Non restituisce mai {@code null}.
     *
     * @return l'utente corrente
     */
    CurrentUser currentUser();

    /**
     * Restituisce tutti gli account attivi di tipo Operatore pagato dal Banco.
     *
     * @return elenco degli operatori attivi, lista vuota se nessuno presente
     */
    List<OperatorAccountView> findActiveOperators();
}
