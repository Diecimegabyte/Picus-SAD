package picus.identity.domain;

import java.util.Optional;

/** Accesso agli account. L'implementazione JPA è nel livello {@code infrastructure}. */
public interface UserAccountRepository {

    /**
     * Cerca un account per username o per email, senza distinguere maiuscole e minuscole.
     *
     * @param usernameOrEmail username o email inseriti al login
     * @return l'account, o {@code Optional} vuoto se non esiste
     */
    Optional<UserAccount> findByUsernameOrEmail(String usernameOrEmail);

    /**
     * Dice se esiste già un account con questo username.
     *
     * @param username lo username da cercare
     * @return {@code true} se esiste
     */
    boolean existsByUsername(String username);

    /**
     * Salva un account.
     *
     * @param account l'account da salvare
     * @return l'account salvato
     */
    UserAccount save(UserAccount account);
}
