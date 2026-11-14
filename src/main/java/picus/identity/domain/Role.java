package picus.identity.domain;

/**
 * Ruolo di un account (US-03, ADR-005).
 *
 * <p>Ha gli stessi valori di {@code picus.identity.api.UserRole}: il dominio non può dipendere da
 * {@code api}, quindi il livello {@code application} converte l'uno nell'altro per nome.
 */
public enum Role {
    OPERATORE_BANCO,
    OPERATORE_OPT,
    OPERATORE_PAGATO_DAL_BANCO,
    AMMINISTRATORE_ACCOUNT
}
