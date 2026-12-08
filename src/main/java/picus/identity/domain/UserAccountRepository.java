package picus.identity.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
     * Cerca un account per identificativo.
     *
     * @param id identificativo dell'account
     * @return l'account, o {@code Optional} vuoto se non esiste
     */
    Optional<UserAccount> findById(UUID id);

    /**
     * Come {@link #findById(UUID)}, ma blocca la riga fino alla fine della transazione: revoca e anonimizzazione
     * dello stesso account aspettano (#175, US-42).
     *
     * @param id identificativo dell'account
     * @return l'account, o {@code Optional} vuoto se non esiste
     */
    Optional<UserAccount> findLockedById(UUID id);

    /** Cerca e blocca un account durante l'aggiornamento dei tentativi MFA. */
    Optional<UserAccount> findLockedByUsernameOrEmail(String usernameOrEmail);

    /**
     * Dice se esiste già un account con questo username.
     *
     * @param username lo username da cercare
     * @return {@code true} se esiste
     */
    boolean existsByUsername(String username);

    /**
     * Dice se esiste già un account con questa email.
     *
     * @param email l'email da cercare, in minuscolo
     * @return {@code true} se esiste
     */
    boolean existsByEmail(String email);

    /**
     * Elenca gli account con uno dei ruoli indicati, in ordine di username.
     *
     * @param roles i ruoli da includere
     * @return gli account trovati, anche revocati
     */
    List<UserAccount> findByRoleInOrderByUsernameAsc(Collection<Role> roles);

    /** Elenca tutti gli account per le operazioni amministrative di sicurezza. */
    List<UserAccount> findAll();

    /**
     * Restituisce le email degli account attivi con il ruolo indicato appartenenti alle organizzazioni date; può includere email vuote.
     *
     * @param role il ruolo richiesto
     * @param ids gli identificativi delle organizzazioni
     * @return le email trovate, solo per account attivi
     */
    List<String> findActiveEmailsByOrganizationIds(Role role, Collection<UUID> ids);

    /**
     * Restituisce le email degli account attivi con il ruolo e gli identificativi indicati; può includere email vuote.
     *
     * @param role il ruolo richiesto
     * @param ids gli identificativi degli account
     * @return le email trovate, solo per account attivi
     */
    List<String> findActiveEmailsByAccountIds(Role role, Collection<UUID> ids);

    /**
     * Salva un account.
     *
     * @param account l'account da salvare
     * @return l'account salvato
     */
    UserAccount save(UserAccount account);
}
