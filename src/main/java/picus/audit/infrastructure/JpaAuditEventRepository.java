package picus.audit.infrastructure;

import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import picus.audit.domain.AuditEvent;
import picus.audit.domain.AuditEventKind;
import picus.audit.domain.AuditEventRepository;
import picus.audit.domain.AuditEventScope;

/**
 * Implementazione JPA append-only del repository degli eventi di audit.
 */
public interface JpaAuditEventRepository
        extends Repository<AuditEvent, UUID>, JpaSpecificationExecutor<AuditEvent>, AuditEventRepository {

    @Override
    AuditEvent save(AuditEvent event);

    @Override
    default Page<AuditEvent> search(
            AuditEventScope scope,
            AuditEventKind eventType,
            Instant from,
            Instant toExclusive,
            Pageable pageable) {
        Specification<AuditEvent> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("scope"), scope));
            if (eventType != null) {
                predicates.add(cb.equal(root.get("eventType"), eventType));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
            }
            if (toExclusive != null) {
                predicates.add(cb.lessThan(root.get("occurredAt"), toExclusive));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return findAll(spec, pageable);
    }

    @Override
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from AuditEvent e where e.occurredAt < :cutoff")
    int deleteByOccurredAtBefore(@Param("cutoff") Instant cutoff);
}