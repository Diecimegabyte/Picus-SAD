package picus.audit.infrastructure;

import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import picus.audit.domain.AuditEvent;
import picus.audit.domain.AuditEventKind;
import picus.audit.domain.AuditEventScope;

/**
 * Frammento di ricerca paginata per gli eventi di audit, privo di operazioni di cancellazione.
 */
interface AuditEventSearchFragment {

    Page<AuditEvent> search(
            AuditEventScope scope,
            AuditEventKind eventType,
            Instant from,
            Instant toExclusive,
            Pageable pageable);
}
