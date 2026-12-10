package picus.identity.domain;

import java.nio.charset.StandardCharsets;

/**
 * Regole di validazione della lunghezza delle password secondo ADR-005 (NIST SP 800-63B-4 con
 * lunghezza minima 12 e limite BCrypt di 72 byte UTF-8).
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 64;
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {}

    /**
     * Verifica che la password rispetti i limiti di lunghezza di ADR-005 prima del calcolo dell'hash.
     *
     * @param password password in chiaro
     * @throws IllegalArgumentException se la password è mancante, troppo corta o troppo lunga
     */
    public static void checkLength(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("La password è obbligatoria");
        }
        int length = password.codePointCount(0, password.length());
        if (length < MIN_LENGTH || length > MAX_LENGTH) {
            throw new IllegalArgumentException("La password deve avere da 12 a 64 caratteri");
        }
        // BCrypt usa solo i primi 72 byte: oltre, Spring Security rifiuta la password.
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new IllegalArgumentException("La password è troppo lunga");
        }
    }
}