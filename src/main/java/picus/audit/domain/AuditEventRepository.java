package picus.audit.domain;

import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Accesso agli eventi di audit. Nessuna operazione di modifica o cancellazione singola è esposta.
 */
public interface AuditEventRepository {

    AuditEvent save(AuditEvent event);

    Page<AuditEvent> search(AuditEventScope scope, AuditEventKind eventType, Instant from, Instant toExclusive, Pageable pageable);

    long deleteByOccurredAtBefore(Instant cutoff);
}