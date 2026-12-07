package picus.audit.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Vista di sola lettura di un evento di audit per la consultazione da interfaccia.
 */
public record AuditEventView(
        UUID id,
        AuditEventType type,
        String actor,
        Instant occurredAt,
        AuditTargetType targetType,
        String targetId,
        String targetLabel) {

    /** Etichetta leggibile dell'oggetto interessato (codice pratica/username se presente, altrimenti ID). */
    public String displayTarget() {
        return (targetLabel != null && !targetLabel.isBlank()) ? targetLabel : targetId;
    }
}