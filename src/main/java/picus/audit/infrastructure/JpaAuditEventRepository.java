package picus.audit.infrastructure;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import picus.audit.domain.AuditEvent;
import picus.audit.domain.AuditEventRepository;

/**
 * Implementazione JPA append-only del repository degli eventi di audit.
 */
public interface JpaAuditEventRepository
        extends Repository<AuditEvent, UUID>, AuditEventRepository, AuditEventSearchFragment {

    @Override
    AuditEvent save(AuditEvent event);

    @Override
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from AuditEvent e where e.occurredAt < :cutoff")
    int deleteByOccurredAtBefore(@Param("cutoff") Instant cutoff);
}
