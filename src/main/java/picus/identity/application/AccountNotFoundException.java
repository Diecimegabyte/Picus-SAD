package picus.identity.application;

/**
 * L'account cercato non esiste o non è gestibile dall'Amministratore Account (US-01). Il messaggio
 * non distingue i due casi.
 */
public class AccountNotFoundException extends RuntimeException {

    /** Crea l'eccezione con un messaggio generico. */
    public AccountNotFoundException() {
        super("Account non trovato");
    }
}
