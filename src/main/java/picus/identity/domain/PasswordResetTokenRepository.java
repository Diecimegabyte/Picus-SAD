package picus.identity.domain;

import java.util.Optional;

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
     * Salva un token.
     *
     * @param token il token da salvare
     * @return il token salvato
     */
    PasswordResetToken save(PasswordResetToken token);
}
