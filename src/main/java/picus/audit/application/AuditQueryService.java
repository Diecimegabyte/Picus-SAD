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
import picus.audit.domain.AuditTargetKind;

/**
 * Consultazione paginata e filtrata dello storico attività, separata per ambito.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditQueryService {

    public static final int DEFAULT_PAGE_SIZE = 20;
    private static final ZoneId APP_ZONE = ZoneId.of("Europe/Rome");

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
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("La data iniziale non può essere successiva alla data finale");
        }
        AuditEventType effectiveType = (requestedType != null && requestedType.getScope() == scope)
                ? requestedType
                : null;
        if (requestedType != null && requestedType.getScope() != scope) {
            return Page.empty(pageable(page));
        }

        Instant from = fromDate != null ? fromDate.atStartOfDay(APP_ZONE).toInstant() : null;
        Instant toExclusive = toDate != null ? toDate.plusDays(1).atStartOfDay(APP_ZONE).toInstant() : null;

        AuditEventKind domainKind = effectiveType == null
                ? null
                : AuditRecordingService.toDomainKind(effectiveType);

        return repository.search(toDomainScope(scope), domainKind, from, toExclusive, pageable(page))
                .map(AuditQueryService::toView);
    }

    private static Pageable pageable(int page) {
        return PageRequest.of(
                Math.max(0, page),
                DEFAULT_PAGE_SIZE,
                Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id")));
    }

    private static AuditEventView toView(AuditEvent event) {
        return new AuditEventView(
                event.getId(),
                toApiType(event.getEventType()),
                event.getActor(),
                event.getOccurredAt(),
                toApiTargetType(event.getTargetType()),
                event.getTargetId(),
                event.getTargetLabel());
    }

    private static AuditEventScope toDomainScope(AuditScope scope) {
        return switch (scope) {
            case BANCO -> AuditEventScope.BANCO;
            case AMMINISTRATORE -> AuditEventScope.AMMINISTRATORE;
        };
    }

    private static AuditEventType toApiType(AuditEventKind kind) {
        return switch (kind) {
            case RICHIESTA_PRESA_IN_CARICO -> AuditEventType.RICHIESTA_PRESA_IN_CARICO;
            case RICHIESTA_PROPOSTA -> AuditEventType.RICHIESTA_PROPOSTA;
            case RICHIESTA_ACCETTATA -> AuditEventType.RICHIESTA_ACCETTATA;
            case RICHIESTA_RIFIUTATA_DA_EROGATORE -> AuditEventType.RICHIESTA_RIFIUTATA_DA_EROGATORE;
            case RICHIESTA_RIFIUTATA -> AuditEventType.RICHIESTA_RIFIUTATA;
            case ACCOUNT_OPT_CREATO -> AuditEventType.ACCOUNT_OPT_CREATO;
            case ACCOUNT_OPERATORE_CREATO -> AuditEventType.ACCOUNT_OPERATORE_CREATO;
            case ACCOUNT_MODIFICATO -> AuditEventType.ACCOUNT_MODIFICATO;
            case ACCOUNT_REVOCATO -> AuditEventType.ACCOUNT_REVOCATO;
            case OPT_REGISTRATA -> AuditEventType.OPT_REGISTRATA;
            case OPT_MODIFICATA -> AuditEventType.OPT_MODIFICATA;
        };
    }

    private static AuditTargetType toApiTargetType(AuditTargetKind targetKind) {
        return switch (targetKind) {
            case PRATICA -> AuditTargetType.PRATICA;
            case ACCOUNT -> AuditTargetType.ACCOUNT;
            case OPT -> AuditTargetType.OPT;
        };
    }
}