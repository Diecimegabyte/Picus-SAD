package it.unina.picus.requests.api;

/**
 * Stati della richiesta visibili agli altri moduli (Proposta, decisione del PO dell'11/11, da validare).
 *
 * <p>Esiste accanto all'enumerazione di dominio {@code RequestStatus}, che resta interna al modulo:
 * l'API non può esporre classi di {@code domain} (regola 5 di {@code docs/architecture/03-module-view.md}).
 * La conversione tra i due enum spetta al livello {@code application} di {@code requests}.
 */
public enum RequestState {

    /** Richiesta inviata dall'OPT richiedente, non ancora presa in carico. */
    INVIATA,

    /** Richiesta presa in carico dal Banco. */
    IN_LAVORAZIONE,

    /** Richiesta accettata da un erogatore. */
    ACCETTATA,

    /** Richiesta rifiutata. */
    RIFIUTATA
}
