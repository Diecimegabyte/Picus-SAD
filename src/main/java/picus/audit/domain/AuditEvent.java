package picus.audit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/**
 * Record immutabile di audit (accountability GDPR, QS-02, QS-03).
 */
@Entity
@Immutable
@Table(
        name = "audit_events",
        indexes = {
                @Index(name = "idx_audit_events_scope_occurred", columnList = "scope, occurredAt"),
                @Index(name = "idx_audit_events_scope_type_occurred", columnList = "scope, eventType, occurredAt")
        })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditEvent {

    private static final Pattern CREDENTIAL_PARAM =
            Pattern.compile("(?i)(password|token)\\s*=\\s*[^\\s&;]+");
    private static final Pattern RESET_PATH =
            Pattern.compile("(?i)(?:https?://[^\\s/]*)?/password-reset\\S*");

    @Id
    @GeneratedValue
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AuditEventScope scope;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private AuditEventKind eventType;

    @Column(nullable = false, length = 100)
    private String actor;

    @Column(nullable = false)
    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AuditTargetKind targetType;

    @Column(nullable = false, length = 100)
    private String targetId;

    @Column(length = 255)
    private String targetLabel;

    @Column(length = 100)
    private String referenceId;

    public AuditEvent(
            AuditEventKind eventType,
            String actor,
            Instant occurredAt,
            AuditTargetKind targetType,
            String targetId,
            String targetLabel) {
        this(eventType, actor, occurredAt, targetType, targetId, targetLabel, null);
    }

    public AuditEvent(
            AuditEventKind eventType,
            String actor,
            Instant occurredAt,
            AuditTargetKind targetType,
            String targetId,
            String targetLabel,
            String referenceId) {
        this.eventType = Objects.requireNonNull(eventType, "Il tipo di evento è obbligatorio");
        this.scope = eventType.getScope();
        this.actor = sanitizeActor(actor);
        this.occurredAt = Objects.requireNonNull(occurredAt, "La data dell'evento è obbligatoria");
        this.targetType = Objects.requireNonNull(targetType, "Il tipo di oggetto è obbligatorio");
        this.targetId = sanitizeIdentifier(targetId, "L'identificativo dell'oggetto è obbligatorio", 100);
        this.targetLabel = targetLabel == null || targetLabel.isBlank()
                ? null
                : sanitizeIdentifier(targetLabel, "", 255);
        this.referenceId = referenceId == null || referenceId.isBlank()
                ? null
                : sanitizeIdentifier(referenceId, "", 100);
    }

    private static String sanitizeActor(String actor) {
        if (actor == null || actor.isBlank()) {
            return "sistema";
        }
        return sanitizeIdentifier(actor, "Autore non valido", 100);
    }

    private static String sanitizeIdentifier(String value, String emptyMessage, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(emptyMessage);
        }
        String masked = RESET_PATH.matcher(value.trim()).replaceAll("[redacted]");
        masked = CREDENTIAL_PARAM.matcher(masked).replaceAll("$1=***");
        if (masked.length() <= maxLength) {
            return masked;
        }
        int cut = maxLength - 1;
        if (Character.isHighSurrogate(masked.charAt(cut - 1))) {
            cut--;
        }
        return masked.substring(0, cut) + "…";
    }
}