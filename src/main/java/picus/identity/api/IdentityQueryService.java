package picus.identity.api;

import java.util.List;

/**
 * Contratto del modulo {@code identity}: consultazione dell'utente corrente e degli operatori.
 *
 * <p>Implementato dal livello {@code application} di {@code identity}. Lo usano {@code requests},
 * {@code providers} e {@code catalog} per l'utente corrente, e {@code communications} (US-24) per
 * l'elenco degli operatori pagati dal Banco ({@code docs/architecture/09-api-dei-moduli.md} §3.1).
 */
public interface IdentityQueryService {

    /**
     * Restituisce l'utente autenticato per la richiesta corrente, con ruolo e organizzazione.
     *
     * <p>Non restituisce mai {@code null}. Senza utente autenticato lancia
     * {@code AuthenticationCredentialsNotFoundException} di Spring Security.
     *
     * @return l'utente corrente
     */
    CurrentUser currentUser();

    /**
     * Restituisce gli account attivi con ruolo Operatore pagato dal Banco, ordinati per username (US-24).
     *
     * <p>Gli account revocati sono esclusi. Il nome mostrato e la tipologia vengono dal profilo
     * dell'operatore; senza profilo valgono lo username e la tipologia «Interno». Nessun dato
     * contrattuale o di contatto esce dal modulo (QS-04).
     *
     * @return elenco degli operatori attivi, lista vuota se nessuno presente
     */
    List<OperatorAccountView> findActiveOperators();
}
