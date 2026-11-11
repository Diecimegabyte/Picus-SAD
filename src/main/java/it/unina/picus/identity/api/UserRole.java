package it.unina.picus.identity.api;

/**
 * Ruoli degli utenti del sistema (Fonte: requisiti, quattro ruoli).
 */
public enum UserRole {

    /** Operatore del Banco. */
    OPERATORE_BANCO,

    /** Operatore di un'OPT (richiedente o erogatrice, a seconda del caso). */
    OPERATORE_OPT,

    /** Operatore pagato dal Banco. */
    OPERATORE_PAGATO_DAL_BANCO,

    /** Amministratore dell'account. */
    AMMINISTRATORE_ACCOUNT
}
