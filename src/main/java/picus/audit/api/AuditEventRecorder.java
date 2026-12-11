package picus.audit.api;

import java.time.Instant;

/**
 * Porta di scrittura degli eventi di audit invocata dai moduli operativi nella stessa transazione.
 *
 * <p>I parametri {@code targetId}, {@code targetLabel} e {@code referenceId} devono contenere esclusivamente
 * identificativi tecnici o codici pratica/username, mai dati degli assistiti (QS-03), password, token o link di reset.
 */
public interface AuditEventRecorder {

    /**
     * Registra un evento di audit all'istante corrente senza riferimento secondario.
     */
    default void record(
            AuditEventType type,
            String actor,
            AuditTargetType targetType,
            String targetId,
            String targetLabel) {
        recordAt(type, actor, Instant.now(), targetType, targetId, targetLabel, null);
    }

    /**
     * Registra un evento di audit all'istante corrente con riferimento strutturato secondario (es. ID proposta).
     */
    default void record(
            AuditEventType type,
            String actor,
            AuditTargetType targetType,
            String targetId,
            String targetLabel,
            String referenceId) {
        recordAt(type, actor, Instant.now(), targetType, targetId, targetLabel, referenceId);
    }

    /**
     * Registra un evento di audit con timestamp esplicito senza riferimento secondario.
     */
    default void recordAt(
            AuditEventType type,
            String actor,
            Instant occurredAt,
            AuditTargetType targetType,
            String targetId,
            String targetLabel) {
        recordAt(type, actor, occurredAt, targetType, targetId, targetLabel, null);
    }

    /**
     * Registra un evento di audit con timestamp esplicito e riferimento strutturato secondario.
     */
    void recordAt(
            AuditEventType type,
            String actor,
            Instant occurredAt,
            AuditTargetType targetType,
            String targetId,
            String targetLabel,
            String referenceId);
}