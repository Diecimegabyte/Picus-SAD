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
            String targetLabel) {
        AuditEventKind kind = type == null ? null : toDomainKind(type);
        AuditTargetKind target = targetType == null ? null : toDomainTarget(targetType);
        repository.save(new AuditEvent(kind, actor, occurredAt, target, targetId, targetLabel));
    }

    @Override
    @Transactional
    public long purgeOlderThan(Instant cutoff) {
        if (cutoff == null) {
            throw new IllegalArgumentException("La data soglia di conservazione è obbligatoria");
        }
        return repository.deleteByOccurredAtBefore(cutoff);
    }

    static AuditEventKind toDomainKind(AuditEventType type) {
        return switch (type) {
            case RICHIESTA_PRESA_IN_CARICO -> AuditEventKind.RICHIESTA_PRESA_IN_CARICO;
            case RICHIESTA_PROPOSTA -> AuditEventKind.RICHIESTA_PROPOSTA;
            case RICHIESTA_ACCETTATA -> AuditEventKind.RICHIESTA_ACCETTATA;
            case RICHIESTA_RIFIUTATA_DA_EROGATORE -> AuditEventKind.RICHIESTA_RIFIUTATA_DA_EROGATORE;
            case RICHIESTA_RIFIUTATA -> AuditEventKind.RICHIESTA_RIFIUTATA;
            case ACCOUNT_OPT_CREATO -> AuditEventKind.ACCOUNT_OPT_CREATO;
            case ACCOUNT_OPERATORE_CREATO -> AuditEventKind.ACCOUNT_OPERATORE_CREATO;
            case ACCOUNT_MODIFICATO -> AuditEventKind.ACCOUNT_MODIFICATO;
            case ACCOUNT_REVOCATO -> AuditEventKind.ACCOUNT_REVOCATO;
            case OPT_REGISTRATA -> AuditEventKind.OPT_REGISTRATA;
            case OPT_MODIFICATA -> AuditEventKind.OPT_MODIFICATA;
        };
    }

    private static AuditTargetKind toDomainTarget(AuditTargetType targetType) {
        return switch (targetType) {
            case PRATICA -> AuditTargetKind.PRATICA;
            case ACCOUNT -> AuditTargetKind.ACCOUNT;
            case OPT -> AuditTargetKind.OPT;
        };
    }
}