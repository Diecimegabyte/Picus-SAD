package picus.audit.application;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.audit.api.AuditEventRecorder;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditRetentionService;
import picus.audit.api.AuditTargetType;
import picus.audit.domain.AuditEvent;
import picus.audit.domain.AuditEventKind;
import picus.audit.domain.AuditEventRepository;
import picus.audit.domain.AuditTargetKind;

/**
 * Registra gli eventi di audit nella transazione del chiamante ed esegue la pulizia per retention (#173).
 */
@Service
@RequiredArgsConstructor
class AuditRecordingService implements AuditEventRecorder, AuditRetentionService {

    private final AuditEventRepository repository;

    @Override
    @Transactional
    public void recordAt(
            AuditEventType type,
            String actor,
            Instant occurredAt,
            AuditTargetType targetType,
            String targetId,
            String targetLabel,
            String referenceId) {
        AuditEventKind kind = type == null ? null : AuditEventKind.valueOf(type.name());
        AuditTargetKind target = targetType == null ? null : AuditTargetKind.valueOf(targetType.name());
        repository.save(new AuditEvent(kind, actor, occurredAt, target, targetId, targetLabel, referenceId));
    }

    @Override
    @Transactional
    public long purgeOlderThan(Instant cutoff) {
        if (cutoff == null) {
            throw new IllegalArgumentException("La data soglia di conservazione è obbligatoria");
        }
        return repository.deleteByOccurredAtBefore(cutoff);
    }
}