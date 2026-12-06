package picus.audit.infrastructure;

import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import picus.audit.domain.AuditEvent;
import picus.audit.domain.AuditEventKind;
import picus.audit.domain.AuditEventRepository;
import picus.audit.domain.AuditEventScope;

/**
 * Implementazione JPA del repository degli eventi di audit.
 */
public interface JpaAuditEventRepository
        extends JpaRepository<AuditEvent, UUID>, JpaSpecificationExecutor<AuditEvent>, AuditEventRepository {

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
    @Modifying
    long deleteByOccurredAtBefore(Instant cutoff);
}