package picus.audit.api;

import java.time.Instant;
import java.util.Set;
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
        String targetLabel,
        String referenceId) {

    private static final Set<AuditEventType> PROPOSAL_DECISION_EVENTS = Set.of(
            AuditEventType.OPT_MODIFICA_APPROVATA,
            AuditEventType.OPT_MODIFICA_APPROVATA_ADMIN,
            AuditEventType.OPT_MODIFICA_RIFIUTATA,
            AuditEventType.OPT_MODIFICA_RIFIUTATA_ADMIN);

    /** Costruttore di compatibilità privo di riferimento strutturato. */
    public AuditEventView(
            UUID id,
            AuditEventType type,
            String actor,
            Instant occurredAt,
            AuditTargetType targetType,
            String targetId,
            String targetLabel) {
        this(id, type, actor, occurredAt, targetType, targetId, targetLabel, null);
    }

    /** Etichetta leggibile dell'oggetto interessato (codice pratica/username se presente, altrimenti ID). */
    public String displayTarget() {
        return (targetLabel != null && !targetLabel.isBlank()) ? targetLabel : targetId;
    }

    /** Restituisce l'UUID strutturato della proposta di modifica OPT collegata, solo per eventi di decisione US-34. */
    public String proposalId() {
        if (type == null || !PROPOSAL_DECISION_EVENTS.contains(type) || referenceId == null || referenceId.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(referenceId.trim()).toString();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}