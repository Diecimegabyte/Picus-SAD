package picus.identity.application;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.domain.PasswordPolicy;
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

    static final int MIN_LENGTH = PasswordPolicy.MIN_LENGTH;
    static final int MAX_LENGTH = PasswordPolicy.MAX_LENGTH;
    static final int MAX_BYTES = PasswordPolicy.MAX_BYTES;

    private final UserAccountRepository userAccounts;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void changePassword(String username, String currentPassword, String newPassword) {
        UserAccount account = userAccounts.findByUsernameOrEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("Account non trovato"));
        if (!passwordEncoder.matches(currentPassword, account.getPasswordHash())) {
            throw new IllegalArgumentException("La password attuale non è corretta");
        }
        applyNewPassword(account, newPassword);
    }

    void applyNewPassword(UserAccount account, String newPassword) {
        checkLength(newPassword);
        if (passwordEncoder.matches(newPassword, account.getPasswordHash())) {
            throw new IllegalArgumentException("La nuova password deve essere diversa da quella attuale");
        }
        account.changePassword(passwordEncoder.encode(newPassword));
        userAccounts.save(account);
    }

    static void checkLength(String password) {
        PasswordPolicy.checkLength(password);
    }
}