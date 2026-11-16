package picus.identity.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.domain.PasswordResetToken;
import picus.identity.domain.PasswordResetTokenRepository;
import picus.identity.domain.ResetLinkSender;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/**
 * Reset della password dimenticata tramite link via email (US-02, Fase C).
 *
 * <p>Il link vale 30 minuti e una sola volta. Un nuovo link annulla i precedenti, e un reset riuscito annulla
 * tutti i link dell'account. Il token è casuale e nel database c'è solo il suo hash
 * SHA-256. La richiesta non rivela se l'email esiste. Il link usa {@code picus.base-url}, mai l'header Host.
 */
@Service
public class PasswordResetService {

    static final Duration TOKEN_VALIDITY = Duration.ofMinutes(30);

    private final UserAccountRepository userAccounts;
    private final PasswordResetTokenRepository tokens;
    private final ResetLinkSender resetLinkSender;
    private final PasswordService passwordService;
    private final String baseUrl;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(
            UserAccountRepository userAccounts,
            PasswordResetTokenRepository tokens,
            ResetLinkSender resetLinkSender,
            PasswordService passwordService,
            @Value("${picus.base-url}") String baseUrl) {
        this.userAccounts = userAccounts;
        this.tokens = tokens;
        this.resetLinkSender = resetLinkSender;
        this.passwordService = passwordService;
        this.baseUrl = baseUrl;
    }

    /**
     * Crea un token e invia il link all'email dell'account. Se l'account non esiste non succede nulla.
     *
     * @param usernameOrEmail username o email inseriti nella richiesta
     */
    @Transactional
    public void requestReset(String usernameOrEmail) {
        UserAccount account = userAccounts.findByUsernameOrEmail(usernameOrEmail).orElse(null);
        if (account == null || !account.isActive()) {
            return;
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        invalidateUnusedTokens(account.getId());
        tokens.save(new PasswordResetToken(sha256Hex(rawToken), account.getId(), Instant.now().plus(TOKEN_VALIDITY)));
        resetLinkSender.send(account.getEmail(), baseUrl + "/password-reset?token=" + rawToken);
    }

    /**
     * Imposta la nuova password se il token è valido. Il token si segna come usato solo dopo che la password è stata accettata.
     *
     * @param rawToken token ricevuto nel link
     * @param newPassword nuova password, in chiaro
     * @throws IllegalArgumentException se il link non è valido o è scaduto, o se la nuova password non è valida
     */
    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        PasswordResetToken token = tokens.findByTokenHash(sha256Hex(rawToken))
            .filter(t -> t.isUsableAt(Instant.now()))
            .orElseThrow(() -> new IllegalArgumentException("Il link non è valido o è scaduto. Chiedine uno nuovo."));
        UserAccount account = userAccounts.findById(token.getUserAccountId())
            .filter(UserAccount::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Il link non è valido o è scaduto. Chiedine uno nuovo."));
        passwordService.applyNewPassword(account, newPassword);
        invalidateUnusedTokens(account.getId());
        token.markUsed();
        tokens.save(token);
    }

    /** Segna come usati tutti i link ancora non usati dell'account. */
    private void invalidateUnusedTokens(UUID userAccountId) {
        for (PasswordResetToken unused : tokens.findByUserAccountIdAndUsedFalse(userAccountId)) {
            unused.markUsed();
            tokens.save(unused);
        }
    }

    private static String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 non disponibile", e);
        }
    }
}
