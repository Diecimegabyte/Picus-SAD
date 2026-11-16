package picus.identity.application;

import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/**
 * Cambio della password dell'utente autenticato (US-02, Fase B).
 *
 * <p>Le regole sulla password seguono ADR-005: NIST SP 800-63B-4, tranne la lunghezza minima, che
 * qui è 12 invece di 15. Non ci sono regole di composizione (maiuscole, cifre, simboli).
 */
@Service
@RequiredArgsConstructor
public class PasswordService {

    static final int MIN_LENGTH = 12;
    static final int MAX_LENGTH = 64;
    static final int MAX_BYTES = 72;

    private final UserAccountRepository userAccounts;
    private final PasswordEncoder passwordEncoder;

    /**
     * Cambia la password se la password attuale è corretta e la nuova rispetta le regole di ADR-005.
     *
     * @param username username o email dell'utente autenticato
     * @param currentPassword password attuale, in chiaro
     * @param newPassword nuova password, in chiaro
     * @throws IllegalArgumentException se l'account non esiste, la password attuale è errata o la nuova non è valida
     */
    @Transactional
    public void changePassword(String username, String currentPassword, String newPassword) {
        UserAccount account = userAccounts.findByUsernameOrEmail(username)
            .orElseThrow(() -> new IllegalArgumentException("Account non trovato"));
        if (!passwordEncoder.matches(currentPassword, account.getPasswordHash())) {
            throw new IllegalArgumentException("La password attuale non è corretta");
        }
        applyNewPassword(account, newPassword);
    }

    /**
     * Controlla la nuova password secondo ADR-005 e la salva come nuovo hash. Usata dal cambio password e dal reset.
     *
     * @param account account a cui assegnare la password
     * @param newPassword nuova password, in chiaro
     * @throws IllegalArgumentException se la nuova password non è valida
     */
    void applyNewPassword(UserAccount account, String newPassword) {
        checkLength(newPassword);
        if (passwordEncoder.matches(newPassword, account.getPasswordHash())) {
            throw new IllegalArgumentException("La nuova password deve essere diversa da quella attuale");
        }
        account.changePassword(passwordEncoder.encode(newPassword));
        userAccounts.save(account);
    }

    /**
     * Controlla la lunghezza secondo ADR-005. Usata anche per la password iniziale scelta
     * dall'Amministratore Account (US-01).
     *
     * @param password password in chiaro
     * @throws IllegalArgumentException se la password è troppo corta o troppo lunga
     */
    static void checkLength(String password) {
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
