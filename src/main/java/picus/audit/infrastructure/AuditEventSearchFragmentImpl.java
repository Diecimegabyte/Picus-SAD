package picus.audit.infrastructure;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.query.QueryUtils;
import picus.audit.domain.AuditEvent;
import picus.audit.domain.AuditEventKind;
import picus.audit.domain.AuditEventScope;

/**
 * Implementazione JPA Criteria della ricerca sul registro attività senza esporre delete(Specification).
 */
@RequiredArgsConstructor
class AuditEventSearchFragmentImpl implements AuditEventSearchFragment {

    private final EntityManager entityManager;

    @Override
    public Page<AuditEvent> search(
            AuditEventScope scope,
            AuditEventKind eventType,
            Instant from,
            Instant toExclusive,
            Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<AuditEvent> query = cb.createQuery(AuditEvent.class);
        Root<AuditEvent> root = query.from(AuditEvent.class);
        query.where(buildPredicates(cb, root, scope, eventType, from, toExclusive));
        query.orderBy(QueryUtils.toOrders(pageable.getSort(), root, cb));

        TypedQuery<AuditEvent> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult((int) pageable.getOffset());
        typedQuery.setMaxResults(pageable.getPageSize());
        List<AuditEvent> content = typedQuery.getResultList();

        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<AuditEvent> countRoot = countQuery.from(AuditEvent.class);
        countQuery.select(cb.count(countRoot));
        countQuery.where(buildPredicates(cb, countRoot, scope, eventType, from, toExclusive));
        long total = entityManager.createQuery(countQuery).getSingleResult();

        return new PageImpl<>(content, pageable, total);
    }

    private static Predicate[] buildPredicates(
            CriteriaBuilder cb,
            Root<AuditEvent> root,
            AuditEventScope scope,
            AuditEventKind eventType,
            Instant from,
            Instant toExclusive) {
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
        return predicates.toArray(Predicate[]::new);
    }
}
