package picus.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Convert;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import picus.shared.domain.SensitiveStringConverter;

/**
 * Account con cui una persona accede a PICUS (US-02).
 *
 * <p>Si accede con lo username o con l'email. La password è salvata solo come hash (ADR-005). Gli
 * Operatori OPT hanno sempre un'organizzazione; gli utenti del Banco non ne hanno, come dice
 * {@code CurrentUser} in {@code identity.api}. Non contiene dati anagrafici. Username ed email sono
 * salvati in minuscolo, così l'unicità nel database vale anche ignorando maiuscole e minuscole.
 *
 * <p>Un account revocato resta nel database ma non può più accedere (US-01). Creazione, modifica e
 * revoca registrano autore e data (QS-02). I dati anagrafici degli operatori sono in
 * {@link OperatorProfile}, quelli delle OPT nel modulo {@code organizations}.
 */
@Entity
@Table(name = "user_accounts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAccount {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Role role;

    private UUID organizationId;

    @Column(nullable = false)
    private boolean passwordChangeRequired;

    @Column(nullable = false)
    private boolean active = true;

    @Convert(converter = SensitiveStringConverter.class)
    @Column(length = 128)
    @Getter(AccessLevel.NONE)
    private String mfaSecret;

    @Column(nullable = false)
    private boolean mfaEnabled;

    @Column(nullable = false)
    private boolean mfaReactivationRequired;

    @Column(length = 100)
    private String mfaReactivationTokenHash;

    @Column(length = 1000)
    private String mfaRecoveryCodeHashes;

    @Column(nullable = false)
    private int mfaFailedAttempts;

    private Instant mfaLockedUntil;

    @Column(nullable = false)
    private long mfaLastUsedStep = -1;

    @Column(nullable = false)
    private boolean demoAccount;

    @Column(length = 100)
    private String createdBy;

    private Instant createdAt;

    @Column(length = 100)
    private String updatedBy;

    private Instant updatedAt;

    @Column(length = 100)
    private String revokedBy;

    private Instant revokedAt;

    @Column(length = 100)
    private String anonymizedBy;

    private Instant anonymizedAt;

    /**
     * Crea un account.
     *
     * @param username nome di accesso, senza {@code @} per non confondersi con un'email
     * @param email email di accesso
     * @param passwordHash hash della password, mai la password in chiaro
     * @param role ruolo dell'account
     * @param organizationId organizzazione, obbligatoria per gli Operatori OPT e assente per gli altri ruoli
     * @param passwordChangeRequired {@code true} se al primo accesso l'utente deve cambiare la password
     */
    public UserAccount(String username, String email, String passwordHash, Role role, UUID organizationId,
                       boolean passwordChangeRequired) {
        if (username == null || username.isBlank() || username.contains("@")) {
            throw new IllegalArgumentException("Lo username è obbligatorio e non può contenere '@'");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("L'email non è valida");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("L'hash della password è obbligatorio");
        }
        if (role == null) {
            throw new IllegalArgumentException("Il ruolo è obbligatorio");
        }
        if ((role == Role.OPERATORE_OPT) != (organizationId != null)) {
            throw new IllegalArgumentException("Solo gli Operatori OPT hanno un'organizzazione, ed è obbligatoria");
        }
        this.username = username.toLowerCase(Locale.ROOT);
        this.email = email.toLowerCase(Locale.ROOT);
        this.passwordHash = passwordHash;
        this.role = role;
        this.organizationId = organizationId;
        this.passwordChangeRequired = passwordChangeRequired;
    }

    /**
     * Sostituisce l'hash della password e toglie l'obbligo di cambiarla.
     *
     * @param newPasswordHash hash della nuova password, mai la password in chiaro
     */
    public void changePassword(String newPasswordHash) {
        requireActive();
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new IllegalArgumentException("L'hash della nuova password è obbligatorio");
        }
        this.passwordHash = newPasswordHash;
        this.passwordChangeRequired = false;
    }

    /**
     * Registra chi ha creato l'account e quando (US-01, QS-02). Gli account demo non lo registrano.
     *
     * @param actor username di chi ha creato l'account
     * @param at istante della creazione
     */
    public void recordCreation(String actor, Instant at) {
        this.createdBy = requiredActor(actor);
        this.createdAt = Objects.requireNonNull(at, "La data è obbligatoria");
    }

    /**
     * Cambia l'email di accesso e registra chi l'ha modificata e quando (US-01, QS-02).
     *
     * @param newEmail nuova email
     * @param actor username di chi modifica
     * @param at istante della modifica
     */
    public void changeEmail(String newEmail, String actor, Instant at) {
        requireActive();
        if (newEmail == null || !newEmail.contains("@")) {
            throw new IllegalArgumentException("L'email non è valida");
        }
        this.email = newEmail.trim().toLowerCase(Locale.ROOT);
        recordUpdate(actor, at);
    }

    private void requireActive() {
        if (!active) {
            throw new IllegalStateException("L'account è revocato e non si può modificare");
        }
    }

    /**
     * Registra chi ha modificato l'account, o i suoi dati anagrafici, e quando (US-01, QS-02).
     *
     * @param actor username di chi modifica
     * @param at istante della modifica
     */
    public void recordUpdate(String actor, Instant at) {
        this.updatedBy = requiredActor(actor);
        this.updatedAt = Objects.requireNonNull(at, "La data è obbligatoria");
    }

    /**
     * Revoca l'account senza eliminare i dati associati (US-01, criteri 3 e 4). Dopo la revoca l'utente
     * non può più accedere; la revoca è definitiva.
     *
     * @param actor username di chi revoca
     * @param at istante della revoca
     * @throws IllegalStateException se l'account è già revocato
     */
    public void revoke(String actor, Instant at) {
        if (!active) {
            throw new IllegalStateException("L'account è già revocato");
        }
        String author = requiredActor(actor);
        Instant when = Objects.requireNonNull(at, "La data è obbligatoria");
        this.active = false;
        this.revokedBy = author;
        this.revokedAt = when;
    }

    /**
     * Dice se l'account è già stato sottoposto ad anonimizzazione GDPR (art. 17 GDPR, #175).
     *
     * @return {@code true} se anonimizzato
     */
    public boolean isAnonymized() {
        return anonymizedAt != null;
    }

    public String mfaSecretForVerification() {
        return mfaSecret;
    }

    public boolean isMfaRequired() {
        return !demoAccount && (role == Role.OPERATORE_BANCO || role == Role.AMMINISTRATORE_ACCOUNT);
    }

    public void markAsDemoAccount() {
        demoAccount = true;
    }

    public void enableMfa(String secret, String recoveryCodeHashes) {
        requireActive();
        if (secret == null || secret.isBlank() || recoveryCodeHashes == null || recoveryCodeHashes.isBlank()) {
            throw new IllegalArgumentException("Il segreto e i codici di recupero sono obbligatori");
        }
        mfaSecret = secret;
        mfaRecoveryCodeHashes = recoveryCodeHashes;
        mfaEnabled = true;
        mfaReactivationRequired = false;
        mfaReactivationTokenHash = null;
        mfaFailedAttempts = 0;
        mfaLockedUntil = null;
        mfaLastUsedStep = -1;
    }

    public boolean consumeRecoveryCode(String hashedCode) {
        if (!mfaEnabled || hashedCode == null || mfaRecoveryCodeHashes == null) {
            return false;
        }
        String[] hashes = mfaRecoveryCodeHashes.split(",");
        for (int index = 0; index < hashes.length; index++) {
            if (java.security.MessageDigest.isEqual(
                    hashes[index].getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                    hashedCode.getBytes(java.nio.charset.StandardCharsets.US_ASCII))) {
                hashes[index] = "";
                mfaRecoveryCodeHashes = String.join(",", hashes);
                return true;
            }
        }
        return false;
    }

    public void recordMfaFailure(Instant at, Duration lockDuration) {
        Objects.requireNonNull(at, "La data è obbligatoria");
        Objects.requireNonNull(lockDuration, "La durata del blocco è obbligatoria");
        if (mfaLockedUntil != null && at.isBefore(mfaLockedUntil)) {
            return;
        }
        mfaLockedUntil = null;
        mfaFailedAttempts++;
        if (mfaFailedAttempts >= 5) {
            mfaLockedUntil = at.plus(lockDuration);
        }
    }

    public boolean isMfaLockedAt(Instant at) {
        return mfaLockedUntil != null && at.isBefore(mfaLockedUntil);
    }

    public void recordMfaSuccess(long timeStep) {
        mfaFailedAttempts = 0;
        mfaLockedUntil = null;
        mfaLastUsedStep = Math.max(mfaLastUsedStep, timeStep);
    }

    public long getMfaLastUsedStep() {
        return mfaLastUsedStep;
    }

    public void resetMfa() {
        mfaSecret = null;
        mfaEnabled = false;
        mfaReactivationRequired = false;
        mfaReactivationTokenHash = null;
        mfaRecoveryCodeHashes = null;
        mfaFailedAttempts = 0;
        mfaLockedUntil = null;
        mfaLastUsedStep = -1;
    }

    public void requireMfaReactivation(String tokenHash) {
        requireActive();
        if (!mfaEnabled || tokenHash == null || tokenHash.isBlank()) {
            throw new IllegalStateException("È possibile riattivare solo un secondo fattore attivo.");
        }
        resetMfa();
        mfaReactivationRequired = true;
        mfaReactivationTokenHash = tokenHash;
    }

    public boolean consumeMfaReactivationToken(String tokenHash) {
        if (!mfaReactivationRequired || tokenHash == null || mfaReactivationTokenHash == null) {
            return false;
        }
        boolean matches = java.security.MessageDigest.isEqual(
                mfaReactivationTokenHash.getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                tokenHash.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        if (matches) {
            mfaReactivationTokenHash = null;
        }
        return matches;
    }

    /**
     * Anonimizza definitivamente i dati identificativi dell'account (username, email e credenziali).
     * Richiede che l'account sia già stato revocato.
     *
     * @param actor username dell'amministratore che esegue l'operazione
     * @param at istante dell'anonimizzazione
     * @throws IllegalStateException se l'account è ancora attivo o è già stato anonimizzato
     */
    public void anonymize(String actor, Instant at) {
        if (active) {
            throw new IllegalStateException("L'account deve essere revocato prima di poter essere anonimizzato.");
        }
        if (isAnonymized()) {
            throw new IllegalStateException("L'account è già stato anonimizzato.");
        }
        if (this.id == null) {
            throw new IllegalStateException("Impossibile anonimizzare un account non ancora persistito.");
        }
        String author = requiredActor(actor);
        Instant when = Objects.requireNonNull(at, "La data è obbligatoria");
        String anonymousId = "anonimo-" + this.id;
        this.username = anonymousId;
        this.email = anonymousId + "@anonimizzato.local";
        this.passwordHash = "{noop}ANONIMIZZATO-" + UUID.randomUUID();
        this.passwordChangeRequired = false;
        resetMfa();
        this.anonymizedBy = author;
        this.anonymizedAt = when;
    }

    private static String requiredActor(String actor) {
        if (actor == null || actor.isBlank()) {
            throw new IllegalArgumentException("L'autore dell'operazione è obbligatorio");
        }
        return actor;
    }
}