package picus.identity.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Accesso ai token di reset password. L'implementazione JPA è nel livello {@code infrastructure}. */
public interface PasswordResetTokenRepository {

    /**
     * Cerca un token per il suo hash.
     *
     * @param tokenHash hash SHA-256 del token ricevuto nel link
     * @return il token, o {@code Optional} vuoto se non esiste
     */
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    /**
     * I link non ancora usati di un account.
     *
     * @param userAccountId account a cui appartengono i token
     * @return i token non usati dell'account, anche se scaduti; lista vuota se non ce ne sono
     */
    List<PasswordResetToken> findByUserAccountIdAndUsedFalse(UUID userAccountId);

    /**
     * Salva un token.
     *
     * @param token il token da salvare
     * @return il token salvato
     */
    PasswordResetToken save(PasswordResetToken token);

    /**
     * Elimina tutti i token di reset associati all'account indicato (art. 17 GDPR, #175).
     *
     * @param userAccountId identificativo dell'account
     */
    void deleteByUserAccountId(UUID userAccountId);
}