package picus.audit.api;

import java.time.Instant;

/**
 * Porta di scrittura degli eventi di audit invocata dai moduli operativi nella stessa transazione.
 *
 * <p>I parametri {@code targetId} e {@code targetLabel} devono contenere esclusivamente identificativi
 * tecnici o codici pratica/username, mai dati degli assistiti (QS-03), password, token o link di reset.
 */
public interface AuditEventRecorder {

    /**
     * Registra un evento di audit all'istante corrente.
     *
     * @param type tipo di evento
     * @param actor username dell'autore dell'operazione
     * @param targetType tipologia dell'oggetto coinvolto
     * @param targetId identificativo tecnico dell'oggetto (es. UUID)
     * @param targetLabel riferimento sintetico non sensibile (es. {@code Richiesta 00001} o username), facoltativo
     */
    default void record(
            AuditEventType type,
            String actor,
            AuditTargetType targetType,
            String targetId,
            String targetLabel) {
        recordAt(type, actor, Instant.now(), targetType, targetId, targetLabel);
    }

    /**
     * Registra un evento di audit con timestamp esplicito.
     */
    void recordAt(
            AuditEventType type,
            String actor,
            Instant occurredAt,
            AuditTargetType targetType,
            String targetId,
            String targetLabel);
}
