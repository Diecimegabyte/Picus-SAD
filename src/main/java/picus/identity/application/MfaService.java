package picus.identity.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.audit.api.AuditEventRecorder;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditTargetType;
import picus.identity.api.MfaQrCodeGenerator;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@Service
@RequiredArgsConstructor
public class MfaService {

    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserAccountRepository userAccounts;
    private final AuditEventRecorder auditEvents;
    private final MfaQrCodeGenerator qrCodeGenerator;

    @Transactional(readOnly = true)
    UserAccount findAccount(String username) {
        return userAccounts.findByUsernameOrEmail(username)
                .orElseThrow(AccountNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public MfaAccountStatus status(String username) {
        UserAccount account = findAccount(username);
        return statusOf(account);
    }

    @Transactional(readOnly = true)
    public MfaSetupView setupView(String username, String secret) {
        MfaAccountStatus status = status(username);
        String uri = MfaTotp.provisioningUri(status.username(), secret);
        return new MfaSetupView(status.enabled(), status.required(), secret,
                qrCodeGenerator.generatePngBase64(uri));
    }

    public String newSetupSecret() {
        return MfaTotp.newSecret();
    }

    @Transactional
    public boolean authorizeReactivation(String username, String authorizationCode) {
        UserAccount account = userAccounts.findLockedByUsernameOrEmail(username)
                .orElseThrow(AccountNotFoundException::new);
        if (!account.isActive() || authorizationCode == null || authorizationCode.isBlank()
                || !account.consumeMfaReactivationToken(hashReactivationCode(authorizationCode))) {
            return false;
        }
        userAccounts.save(account);
        return true;
    }

    @Transactional
    public MfaEnrollmentResult confirmEnrollment(String username, String secret, String code) {
        return confirmEnrollment(username, secret, code, false);
    }

    @Transactional
    public MfaEnrollmentResult confirmEnrollment(
            String username, String secret, String code, boolean reactivationAuthorized) {
        UserAccount account = userAccounts.findLockedByUsernameOrEmail(username)
                .orElseThrow(AccountNotFoundException::new);
        if (!account.isActive() || account.isMfaEnabled()) {
            return new MfaEnrollmentResult(false, List.of());
        }
        if (account.isMfaReactivationRequired() && !reactivationAuthorized) {
            return new MfaEnrollmentResult(false, List.of());
        }
        Instant now = Instant.now();
        if (account.isMfaLockedAt(now)) {
            return new MfaEnrollmentResult(false, List.of());
        }
        long step = MfaTotp.matchingStep(secret, code, now, -1);
        if (step < 0) {
            account.recordMfaFailure(now, LOCK_DURATION);
            userAccounts.save(account);
            return new MfaEnrollmentResult(false, List.of());
        }
        List<String> recoveryCodes = new ArrayList<>();
        List<String> hashes = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String recoveryCode = MfaTotp.newRecoveryCode();
            recoveryCodes.add(recoveryCode);
            hashes.add(hash(recoveryCode));
        }
        account.enableMfa(secret, String.join(",", hashes));
        account.recordMfaSuccess(step);
        userAccounts.save(account);
        return new MfaEnrollmentResult(true, recoveryCodes);
    }

    @Transactional
    public MfaVerificationResult verify(String username, String code) {
        UserAccount account = userAccounts.findLockedByUsernameOrEmail(username)
                .orElseThrow(AccountNotFoundException::new);
        if (!account.isActive() || !account.isMfaEnabled()) {
            return MfaVerificationResult.INVALID;
        }
        Instant now = Instant.now();
        if (account.isMfaLockedAt(now)) {
            return MfaVerificationResult.LOCKED;
        }
        long step = MfaTotp.matchingStep(account.mfaSecretForVerification(), code, now, account.getMfaLastUsedStep());
        boolean validRecoveryCode = code != null && code.matches("[A-Za-z2-7]{4}(?:-[A-Za-z2-7]{4}){2}");
        boolean valid = step >= 0 || validRecoveryCode && account.consumeRecoveryCode(hash(code));
        if (!valid) {
            account.recordMfaFailure(now, LOCK_DURATION);
            userAccounts.save(account);
            return account.isMfaLockedAt(now) ? MfaVerificationResult.LOCKED : MfaVerificationResult.INVALID;
        }
        account.recordMfaSuccess(step);
        userAccounts.save(account);
        return MfaVerificationResult.SUCCESS;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('AMMINISTRATORE_ACCOUNT')")
    public List<MfaAccountStatus> listAccounts() {
        return userAccounts.findAll().stream()
                .map(MfaService::statusOf)
                .toList();
    }

    @Transactional
    @PreAuthorize("hasRole('AMMINISTRATORE_ACCOUNT')")
    public MfaResetResult reset(UUID accountId, String actor) {
        UserAccount account = userAccounts.findLockedById(accountId).orElseThrow(AccountNotFoundException::new);
        if (account.getUsername().equalsIgnoreCase(actor == null ? "" : actor.trim())) {
            throw new IllegalArgumentException("Non puoi azzerare il tuo secondo fattore.");
        }
        byte[] codeBytes = new byte[32];
        RANDOM.nextBytes(codeBytes);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(codeBytes);
        account.requireMfaReactivation(hashReactivationCode(code));
        userAccounts.save(account);
        auditEvents.record(AuditEventType.ACCOUNT_MFA_AZZERATO, actor, AuditTargetType.ACCOUNT,
                account.getId().toString(), account.getUsername());
        return new MfaResetResult(code);
    }

    private static MfaAccountStatus statusOf(UserAccount account) {
        return new MfaAccountStatus(account.getId(), account.getUsername(), account.getRole(),
                account.isMfaEnabled(), account.isActive(), account.isMfaRequired(),
                account.isMfaReactivationRequired());
    }

    private static String hash(String value) {
        if (value == null) {
            return "";
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.replace("-", "").toUpperCase(java.util.Locale.ROOT)
                            .getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 non disponibile.", exception);
        }
    }

    private static String hashReactivationCode(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.US_ASCII));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 non disponibile.", exception);
        }
    }
}
