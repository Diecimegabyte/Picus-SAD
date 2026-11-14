package picus.identity.domain;

/**
 * Porta per inviare il link di reset della password (US-02, Fase C).
 *
 * <p>L'implementazione con l'email è nel livello {@code infrastructure}.
 */
public interface ResetLinkSender {

    /**
     * Invia il link di reset all'indirizzo dell'account.
     *
     * @param email indirizzo email dell'account
     * @param link link temporaneo per reimpostare la password
     */
    void send(String email, String link);
}
