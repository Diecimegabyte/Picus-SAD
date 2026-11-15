package picus.requests.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto del modulo {@code requests}: consultazione delle richieste da parte di altri moduli.
 *
 * <p>Implementato dal livello {@code application} di {@code requests}. Nell'MVP nessun altro modulo
 * lo usa: è definito come esempio delle slide (Fonte) e per i moduli che leggeranno le richieste
 * dopo l'MVP (Proposta).
 *
 * <p>Entrambi i metodi applicano l'isolamento dell'OPT corrente: l'utente autenticato deve essere un operatore
 * OPT con organizzazione, altrimenti viene lanciata {@code AccessDeniedException}. Un modulo che li chiama mentre
 * è autenticato un altro ruolo (per esempio il Banco) riceve quindi un accesso negato, non i dati.
 */
public interface RequestQueryService {

    /**
     * Cerca una richiesta per identificativo.
     *
     * @param requestId identificativo della richiesta
     * @return la richiesta, oppure {@link Optional#empty()} se non esiste. Non restituisce mai {@code null}
     */
    Optional<RequestView> findById(UUID requestId);

    /**
     * Elenca le richieste inviate da un'organizzazione richiedente.
     *
     * @param organizationId identificativo dell'OPT richiedente
     * @return le richieste dell'organizzazione, in lista vuota se non ne ha. Non restituisce mai {@code null}
     */
    List<RequestView> findByRequestingOrganization(UUID organizationId);
}
