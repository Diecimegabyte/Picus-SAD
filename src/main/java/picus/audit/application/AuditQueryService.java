package picus.audit.application;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditEventView;
import picus.audit.api.AuditScope;
import picus.audit.api.AuditTargetType;
import picus.audit.domain.AuditEvent;
import picus.audit.domain.AuditEventKind;
import picus.audit.domain.AuditEventRepository;
import picus.audit.domain.AuditEventScope;

/**
 * Consultazione paginata e filtrata del registro attività, separata per ambito.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditQueryService {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE = 10_000;
    private static final ZoneId APP_ZONE = ZoneId.of("Europe/Rome");
    private static final LocalDate MIN_DATE = LocalDate.of(1970, 1, 1);
    private static final LocalDate MAX_DATE = LocalDate.of(2999, 12, 31);

    private final AuditEventRepository repository;

    /**
     * Eventi dell'ambito Banco (operazioni sulle pratiche).
     */
    @PreAuthorize("hasRole('OPERATORE_BANCO')")
    public Page<AuditEventView> findBancoEvents(AuditEventType type, LocalDate fromDate, LocalDate toDate, int page) {
        return findByScope(AuditScope.BANCO, type, fromDate, toDate, page);
    }

    /**
     * Eventi dell'ambito Amministratore Account (operazioni su account e OPT).
     */
    @PreAuthorize("hasRole('AMMINISTRATORE_ACCOUNT')")
    public Page<AuditEventView> findAdminEvents(AuditEventType type, LocalDate fromDate, LocalDate toDate, int page) {
        return findByScope(AuditScope.AMMINISTRATORE, type, fromDate, toDate, page);
    }

    private Page<AuditEventView> findByScope(
            AuditScope scope,
            AuditEventType requestedType,
            LocalDate fromDate,
            LocalDate toDate,
            int page) {
        validateDate(fromDate);
        validateDate(toDate);
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("La data iniziale non può essere successiva alla data finale");
        }
        int requestedPage = Math.min(Math.max(0, page), MAX_PAGE);
        if (requestedType != null && requestedType.getScope() != scope) {
            return Page.empty(pageable(requestedPage));
        }

        Instant from = fromDate != null ? fromDate.atStartOfDay(APP_ZONE).toInstant() : null;
        Instant toExclusive = toDate != null ? toDate.plusDays(1).atStartOfDay(APP_ZONE).toInstant() : null;

        AuditEventScope domainScope = AuditEventScope.valueOf(scope.name());
        AuditEventKind domainKind = requestedType == null ? null : AuditEventKind.valueOf(requestedType.name());

        Page<AuditEvent> result = repository.search(domainScope, domainKind, from, toExclusive, pageable(requestedPage));
        if (requestedPage > 0 && result.getTotalPages() > 0 && requestedPage >= result.getTotalPages()) {
            result = repository.search(domainScope, domainKind, from, toExclusive, pageable(result.getTotalPages() - 1));
        }
        return result.map(AuditQueryService::toView);
    }

    private static void validateDate(LocalDate date) {
        if (date != null && (date.isBefore(MIN_DATE) || date.isAfter(MAX_DATE))) {
            throw new IllegalArgumentException("La data deve essere compresa tra il 1970 e il 2999");
        }
    }

    private static Pageable pageable(int page) {
        return PageRequest.of(
                page,
                DEFAULT_PAGE_SIZE,
                Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id")));
    }

    private static AuditEventView toView(AuditEvent event) {
        return new AuditEventView(
                event.getId(),
                AuditEventType.valueOf(event.getEventType().name()),
                event.getActor(),
                event.getOccurredAt(),
                AuditTargetType.valueOf(event.getTargetType().name()),
                event.getTargetId(),
                event.getTargetLabel(),
                event.getReferenceId());
    }
}