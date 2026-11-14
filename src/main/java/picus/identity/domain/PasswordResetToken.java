package picus.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Link temporaneo per reimpostare la password (US-02, Fase C).
 *
 * <p>Vale 30 minuti e una sola volta. Nel database c'è solo l'hash SHA-256 del token, mai il token.
 */
@Entity
@Table(name = "password_reset_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PasswordResetToken {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private UUID userAccountId;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean used;

    /**
     * Crea un token non ancora usato.
     *
     * @param tokenHash hash SHA-256 del token, in esadecimale
     * @param userAccountId account a cui appartiene il token
     * @param expiresAt istante di scadenza
     */
    public PasswordResetToken(String tokenHash, UUID userAccountId, Instant expiresAt) {
        if (tokenHash == null || userAccountId == null || expiresAt == null) {
            throw new IllegalArgumentException("Hash, account e scadenza del token sono obbligatori");
        }
        this.tokenHash = tokenHash;
        this.userAccountId = userAccountId;
        this.expiresAt = expiresAt;
        this.used = false;
    }

    /**
     * Dice se il token si può ancora usare a un dato istante.
     *
     * @param now istante da verificare
     * @return {@code true} se il token non è stato usato e non è scaduto
     */
    public boolean isUsableAt(Instant now) {
        return !used && now.isBefore(expiresAt);
    }

    /** Segna il token come usato: non si può più usare. */
    public void markUsed() {
        this.used = true;
    }
}
