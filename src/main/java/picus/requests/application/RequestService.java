package picus.requests.application;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.audit.api.AuditEventRecorder;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditTargetType;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.AccountMailNotice;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderType;
import picus.providers.api.ProviderView;
import picus.providers.api.WeeklySlotView;
import picus.requests.domain.AppointmentDetails;
import picus.requests.domain.AppointmentOutcome;
import picus.requests.domain.OutcomeNotification;
import picus.requests.domain.ProviderLoad;
import picus.requests.domain.ProposalStatus;
import picus.requests.domain.OutcomeNotificationRepository;
import picus.requests.domain.InvalidTransitionException;
import picus.requests.domain.RequestProposal;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ResolvedProposalPage;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/** Casi d'uso separati OPT/Banco; nessuna dipendenza dagli interni di identity o da JPA. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RequestService {
    private static final Logger LOG = LoggerFactory.getLogger(RequestService.class);
    private static final ZoneId ROME = ZoneId.of("Europe/Rome");
    private final ServiceRequestRepository requests;
    private final IdentityQueryService identity;
    private final CatalogQueryService catalog;
    private final ProviderQueryService providers;
    private final OutcomeNotificationRepository notifications;
    private final ApplicationEventPublisher events;
    private final AuditEventRecorder auditEvents;

    @Transactional
    public UUID submitRequest(SubmitRequestCommand command) {
        UUID organizationId = optOrganization();
        if (!catalog.activeMeasures().stream().anyMatch(measure -> measure.id().equals(command.measureId()))) {
            throw new IllegalArgumentException("Selezionare una misura disponibile.");
        }
        ServiceRequest request = requests.save(new ServiceRequest(organizationId,
            command.measureId(), command.recipientType(), command.note()));
        audit("INVIATA", request.getId(), null);
        return request.getId();
    }

    public List<RequestDetails> listForOpt() {
        return requests.findByOrganizationId(optOrganization()).stream().map(this::details).toList();
    }

    public Optional<RequestDetails> findForOpt(UUID id) {
        return findEntityForOpt(id).map(this::details);
    }

    public List<RequestDetails> listForBanco() {
        requireRole(UserRole.OPERATORE_BANCO);
        return requests.findAllForBanco().stream()
            .map(this::details).toList();
    }

    /** Pratiche chiuse (Accettate, Rifiutate) mostrate per sezione nell'elenco Banco. */
    static final int CLOSED_SHOWN = 50;

    /** Elenco Banco in quattro sezioni, FIFO in ciascuna; solo la prima Inviata si apre. */
    public BancoRequestList listGroupedForBanco() {
        requireRole(UserRole.OPERATORE_BANCO);
        List<ServiceRequest> ordered = new ArrayList<>(requests.findOpenForBanco());
        // Le chiuse crescono per sempre: solo le più recenti, riportate in ordine di arrivo.
        for (RequestStatus closed : List.of(RequestStatus.ACCETTATA, RequestStatus.RIFIUTATA)) {
            List<ServiceRequest> latest = new ArrayList<>(requests.findLatestForBanco(closed, 0, CLOSED_SHOWN));
            Collections.reverse(latest);
            ordered.addAll(latest);
        }
        UUID head = firstSubmitted(ordered).map(ServiceRequest::getId).orElse(null);
        List<BancoRequestRow> rows = new ArrayList<>();
        Instant now = Instant.now();
        int queuePosition = 0;
        for (int i = 0; i < ordered.size(); i++) {
            ServiceRequest request = ordered.get(i);
            boolean submitted = request.getStatus() == RequestStatus.INVIATA;
            Integer position = submitted ? ++queuePosition : null;
            boolean canOpen = !submitted || Objects.equals(request.getId(), head);
            // L'attesa conta solo per le pratiche ancora da chiudere (Inviata e In lavorazione).
            boolean open = submitted || request.getStatus() == RequestStatus.IN_LAVORAZIONE;
            long waitingDays = open ? daysBetween(request.getCreatedAt(), now) : 0;
            rows.add(new BancoRequestRow(request.getId(), request.getNumber(), measureNameOf(request), request.getRecipientType(),
                request.getCreatedAt(), request.getStatus(), canOpen, position, waitingDays));
        }
        return new BancoRequestList(
            ofStatus(rows, RequestStatus.INVIATA), ofStatus(rows, RequestStatus.IN_LAVORAZIONE),
            ofStatus(rows, RequestStatus.ACCETTATA), ofStatus(rows, RequestStatus.RIFIUTATA),
            requests.countByStatusForBanco(RequestStatus.ACCETTATA), requests.countByStatusForBanco(RequestStatus.RIFIUTATA));
    }

    /**
     * Tutte le pratiche chiuse con lo stato indicato, dalla più recente, una pagina alla volta. Comprende le
     * rifiutate senza proposte, che lo storico delle proposte non può mostrare.
     *
     * @param status {@link RequestStatus#ACCETTATA} oppure {@link RequestStatus#RIFIUTATA}
     * @param page pagina richiesta, da 0; oltre l'ultima la pagina è vuota
     */
    public BancoClosedPage listClosedForBanco(RequestStatus status, int page) {
        requireRole(UserRole.OPERATORE_BANCO);
        if (status != RequestStatus.ACCETTATA && status != RequestStatus.RIFIUTATA) {
            throw new IllegalArgumentException("Stato non chiuso: " + status);
        }
        long total = requests.countByStatusForBanco(status);
        // Il confronto precede la query: un numero di pagina enorme non arriva all'offset del database.
        List<BancoRequestRow> rows = (long) page * CLOSED_SHOWN >= total ? List.of()
            : requests.findLatestForBanco(status, page, CLOSED_SHOWN).stream()
                .map(request -> new BancoRequestRow(request.getId(), request.getNumber(), measureNameOf(request),
                    request.getRecipientType(), request.getCreatedAt(), request.getStatus(), true, null, 0))
                .toList();
        return new BancoClosedPage(status, rows, page, (page + 1L) * CLOSED_SHOWN < total);
    }

    /** Righe lette per volta dall'export delle chiuse: la memoria non dipende da quante sono in tutto. */
    static final int EXPORT_CHUNK = 500;

    /**
     * Tutte le pratiche chiuse con lo stato indicato, dalla più recente, senza pagine: è il CSV della pagina
     * «Tutte le richieste accettate / rifiutate» (US-33). Le stesse righe di {@link #listClosedForBanco}, una pagina
     * dopo l'altra; il nome di ogni misura si legge dal catalogo una volta sola.
     *
     * @param status {@link RequestStatus#ACCETTATA} oppure {@link RequestStatus#RIFIUTATA}
     * @return le righe, dalla più recente
     */
    public List<BancoRequestRow> listAllClosedForBanco(RequestStatus status) {
        requireRole(UserRole.OPERATORE_BANCO);
        if (status != RequestStatus.ACCETTATA && status != RequestStatus.RIFIUTATA) {
            throw new IllegalArgumentException("Stato non chiuso: " + status);
        }
        // shortcut: i blocchi da EXPORT_CHUNK limitano le letture, non la memoria: tutte le righe restano in una lista.
        // Va bene per i volumi della demo (qualche migliaio di richieste); oltre, scrivere il CSV in streaming blocco per blocco.
        Map<UUID, String> measureNames = new HashMap<>();
        List<BancoRequestRow> rows = new ArrayList<>();
        for (int page = 0; ; page++) {
            List<ServiceRequest> chunk = requests.findLatestForBanco(status, page, EXPORT_CHUNK);
            for (ServiceRequest request : chunk) {
                String measure = measureNames.computeIfAbsent(request.getMeasureId(), id -> measureNameOf(request));
                rows.add(new BancoRequestRow(request.getId(), request.getNumber(), measure, request.getRecipientType(),
                    request.getCreatedAt(), request.getStatus(), true, null, 0));
            }
            if (chunk.size() < EXPORT_CHUNK) {
                return rows;
            }
        }
    }

    private static List<BancoRequestRow> ofStatus(List<BancoRequestRow> rows, RequestStatus status) {
        return rows.stream().filter(row -> row.status() == status).toList();
    }

    /** Giorni interi tra l'arrivo e adesso; un arrivo nel futuro (orologi sfasati) conta zero. */
    static long daysBetween(Instant from, Instant now) {
        return Math.max(0, Duration.between(from, now).toDays());
    }

    public Optional<BancoRequestDetails> findForBanco(UUID id) {
        requireRole(UserRole.OPERATORE_BANCO);
        UUID nextInQueue = requests.findOldestSubmittedIdForBanco().orElse(null);
        return requests.findByIdForBanco(id).map(request -> {
            List<ProposalDetails> proposals = request.getProposals().stream()
                .map(p -> new ProposalDetails(p.getId(), p.getProviderId(), providerNameOf(p.getProviderId()),
                    p.getProposedAt(),
                    p.getResolvedAt(), p.getStatus())).toList();
            ProposalDetails pending = proposals.stream()
                .filter(p -> p.id().equals(request.getPendingProposalId())).findFirst().orElse(null);
            List<ProviderView> offering =
                providers.findProvidersOffering(request.getMeasureId(), request.getOrganizationId());
            Map<UUID, Long> accepted = offering.isEmpty() ? Map.of()
                : requests.countAcceptedProposalsByProviderId(offering.stream().map(ProviderView::id).toList());
            List<ProviderView> candidates = rankCandidates(offering, accepted);
            // Il suggerito è il primo candidato della lista non filtrata: il filtro della pagina non lo sposta.
            UUID suggested = candidates.isEmpty() ? null : candidates.get(0).id();
            // L'appuntamento lo fissa il Banco per qualunque erogatore (US-42), anche dopo «Non svolto» (US-41).
            boolean bancoSchedules = request.getStatus() == RequestStatus.ACCETTATA && request.getAppointment().isEmpty();
            boolean centroAccepted = request.getStatus() == RequestStatus.ACCETTATA
                && request.acceptedProviderId().map(this::isWithoutAccount).orElse(false);
            Instant now = Instant.now();
            boolean pendingAppointment = request.getAppointment().filter(a -> !a.hasOutcome()).isPresent();
            boolean canRecordCentroOutcome = centroAccepted && pendingAppointment
                && request.getAppointment().filter(a -> a.isAwaitingOutcomeAt(now)).isPresent();
            boolean waitingCentroAppointmentTime = centroAccepted && pendingAppointment && !canRecordCentroOutcome;
            return new BancoRequestDetails(details(request), request.getNumber(), proposals, pending,
                candidates, suggested, accepted, request.getOrganizationId(),
                actionsFor(request, pending, nextInQueue, candidates, bancoRecordsAnswer(pending), bancoSchedules,
                    canRecordCentroOutcome, waitingCentroAppointmentTime),
                request.getAppointment().map(AppointmentView::of).orElse(null),
                loadsOf(candidates, request.getMeasureId()));
        });
    }

    /** Capacità per la misura e carico del trimestre in corso di ogni candidato: due query per tutti (US-31). */
    private Map<UUID, CandidateLoad> loadsOf(List<ProviderView> candidates, UUID measureId) {
        if (candidates.isEmpty()) { return Map.of(); }
        LocalDate start = quarterStart(LocalDate.now(ROME));
        Map<UUID, ProviderLoad> loads = requests.loadByProviderId(candidates.stream().map(ProviderView::id).toList(),
            start.atStartOfDay(ROME).toInstant(), start.plusMonths(3).atStartOfDay(ROME).toInstant());
        Map<UUID, List<WeeklySlotView>> slots = providers.findDeclaredSlotsByOrganization(measureId);
        Map<UUID, CandidateLoad> result = new HashMap<>();
        candidates.forEach(provider -> {
            ProviderLoad load = loads.getOrDefault(provider.id(), ProviderLoad.NONE);
            List<WeeklySlotView> declared = provider.organizationId() == null
                ? List.of() : slots.getOrDefault(provider.organizationId(), List.of());
            result.put(provider.id(), new CandidateLoad(declared.stream().map(WeeklySlotView::label).toList(),
                load.accepted(), load.pending()));
        });
        return result;
    }

    /** Primo giorno del trimestre solare che contiene {@code day}. */
    static LocalDate quarterStart(LocalDate day) {
        return day.withDayOfMonth(1).withMonth((day.getMonthValue() - 1) / 3 * 3 + 1);
    }

    /** Applica i criteri US-08b ai candidati compatibili con la misura della richiesta. */
    private List<ProviderView> rankCandidates(List<ProviderView> candidates, Map<UUID, Long> accepted) {
        if (candidates.isEmpty()) { return candidates; }

        // Il Centro interviene da remoto: la sua sede non conta come disponibilità in zona.
        boolean hasNearbyProvider = candidates.stream()
            .anyMatch(provider -> provider.type() != ProviderType.CENTRO_PICUS && provider.proximityRank() < 2);
        int centroPosition = hasNearbyProvider ? 2 : 0;

        Comparator<ProviderView> comparator = Comparator
            .comparingInt((ProviderView provider) -> provider.type() == ProviderType.CENTRO_PICUS ? centroPosition : 1)
            .thenComparingInt(ProviderView::proximityRank)
            .thenComparingInt(provider -> typeRank(provider.type()))
            .thenComparingLong(provider -> accepted.getOrDefault(provider.id(), 0L))
            .thenComparing(ProviderView::displayName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(provider -> provider.id().toString());

        return candidates.stream().sorted(comparator).toList();
    }

    /** Rank del tipo per l'ordinamento secondario (US-08b, criterio 1). */
    private static int typeRank(ProviderType type) {
        return switch (type) {
            case OPERATORE_PAGATO_DAL_BANCO -> 0;
            // Solo gli operatori pagati dal Banco fanno parte del programma (US-08b, criterio 1).
            case OPERATORE_OPT -> 1;
            case OPT_EROGATRICE -> 1;
            case CENTRO_PICUS -> 2;
        };
    }

    /** Il Banco registra la risposta solo se il candidato non ha un account (Centro PICUS). */
    private boolean bancoRecordsAnswer(ProposalDetails pending) {
        return pending == null || isWithoutAccount(pending.providerId());
    }

    /** Erogatore senza account (Centro PICUS): il Banco risponde e registra l'esito al suo posto. */
    boolean isWithoutAccount(UUID providerId) {
        return providers.findById(providerId)
            .map(provider -> provider.organizationId() == null && provider.accountUserId() == null)
            .orElse(true);
    }

    private static BancoActions actionsFor(ServiceRequest request, ProposalDetails pending, UUID nextInQueue,
            List<ProviderView> candidates, boolean bancoRecordsAnswer, boolean canScheduleAppointment,
            boolean canRecordCentroOutcome, boolean waitingCentroAppointmentTime) {
        boolean submitted = request.getStatus() == RequestStatus.INVIATA;
        boolean inProgress = request.getStatus() == RequestStatus.IN_LAVORAZIONE;
        boolean first = Objects.equals(request.getId(), nextInQueue);
        return new BancoActions(
            submitted && first,
            submitted && !first,
            inProgress,
            inProgress && pending == null && !candidates.isEmpty(),
            inProgress && pending != null,
            bancoRecordsAnswer,
            inProgress,
            canScheduleAppointment,
            canRecordCentroOutcome,
            waitingCentroAppointmentTime);
    }

    /** La prima richiesta Inviata in ordine di arrivo: è la sola che la presa in carico accetta. */
    private static Optional<ServiceRequest> firstSubmitted(List<ServiceRequest> ordered) {
        return ordered.stream().filter(r -> r.getStatus() == RequestStatus.INVIATA).findFirst();
    }

    @Transactional
    public void takeCharge(UUID id) {
        CurrentUser user = requireRole(UserRole.OPERATORE_BANCO);
        // La query attende la prima riga: non usa SKIP LOCKED, che permetterebbe di scavalcarla.
        var first = requests.findOldestSubmittedForBanco();
        if (first.isEmpty() || !first.get().getId().equals(id)) {
            if (requests.findByIdForBanco(id).isEmpty()) throw new RequestNotFoundException();
            throw new InvalidTransitionException("Prendere in carico la prima richiesta Inviata della coda.");
        }
        var request = first.get();
        request.takeCharge();
        requests.save(request);
        recordAudit(AuditEventType.RICHIESTA_PRESA_IN_CARICO, user.username(), id, request);
        audit("IN_LAVORAZIONE", id, null);
    }

    @Transactional
    public UUID proposeToProvider(UUID id, UUID providerId) {
        return proposeToProvider(id, providerId, true);
    }

    @Transactional
    UUID proposeToProvider(UUID id, UUID providerId, boolean notifyByEmail) {
        return changeForBanco(id, "PROPOSTA", AuditEventType.RICHIESTA_PROPOSTA, request -> {
            // Stessa lista mostrata al Banco: l'OPT richiedente non è mai proposta per la propria richiesta.
            ProviderView candidate = providers.findProvidersOffering(request.getMeasureId(), request.getOrganizationId())
                .stream().filter(provider -> provider.id().equals(providerId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Selezionare un erogatore che offre la misura richiesta."));
            UUID proposalId = request.proposeToProvider(providerId);
            if (notifyByEmail) {
                publishProposalNotice(request, candidate, proposalId);
            }
            return proposalId;
        });
    }

    private void publishProposalNotice(ServiceRequest request, ProviderView candidate, UUID proposalId) {
        UUID organizationId = candidate.organizationId();
        UUID accountId = candidate.accountUserId();
        if (organizationId == null && accountId == null) {
            return;
        }
        String text = "Hai ricevuto una nuova proposta per la pratica "
                + RequestReference.format(request.getNumber()) + ".\nMisura: " + measureNameOf(request);
        events.publishEvent(new AccountMailNotice(proposalId,
                organizationId != null ? Set.of(organizationId) : Set.of(),
                accountId != null ? Set.of(accountId) : Set.of(),
                "PICUS: nuova proposta", text, organizationId != null ? "/opt/proposals" : "/operatore/proposals"));
    }

    @Transactional
    public void recordProviderRefusal(UUID id, UUID proposalId) {
        changeForBanco(id, "RIFIUTO_CANDIDATO", AuditEventType.RICHIESTA_RIFIUTATA_DA_EROGATORE, request -> {
            requireBancoRecordsAnswer(request, proposalId);
            request.recordProviderRefusal(proposalId);
            return proposalId;
        });
    }

    /**
     * Il Banco registra l'accettazione del Centro PICUS insieme all'appuntamento (US-42, criterio 8). La notifica
     * dell'appuntamento la manda {@link AppointmentService#acceptForCentro}, che chiama questo metodo.
     */
    @Transactional
    public void recordAcceptance(UUID id, UUID proposalId, AppointmentDetails appointment) {
        Objects.requireNonNull(appointment, "Appuntamento obbligatorio");
        changeForBanco(id, "ACCETTATA", AuditEventType.RICHIESTA_ACCETTATA, request -> {
            requireBancoRecordsAnswer(request, proposalId);
            request.recordAcceptance(proposalId, appointment, identity.currentUser().userId(), Instant.now());
            return proposalId;
        });
    }

    /** La proposta aperta del Centro PICUS che il Banco sta per accettare con l'appuntamento (US-36, criterio 5). */
    public AppointmentTarget findProposalToAcceptForBanco(UUID id, UUID proposalId) {
        requireRole(UserRole.OPERATORE_BANCO);
        ServiceRequest request = requests.findByIdForBanco(id).orElseThrow(RequestNotFoundException::new);
        requireBancoRecordsAnswer(request, proposalId);
        if (!Objects.equals(proposalId, request.getPendingProposalId())) {
            throw new InvalidTransitionException("La proposta ha già ricevuto una risposta. Aggiornare la pagina.");
        }
        return target(request, proposalId, providerOf(request, proposalId).orElseThrow(RequestNotFoundException::new));
    }

    /** Proposte aperte verso gli erogatori che l'utente risponde (OPT erogatrice o Operatore pagato dal Banco). */
    /** Quante proposte aperte attendono l'utente, senza leggerle: contatore del menu. */
    public long countPendingProposalsForCandidate() {
        List<UUID> providerIds = answerableProviderIds(currentCandidate());
        return providerIds.isEmpty() ? 0 : requests.countWithOpenProposalTo(providerIds);
    }

    public List<CandidateProposalView> listPendingProposalsForCandidate() {
        List<UUID> providerIds = answerableProviderIds(currentCandidate());
        if (providerIds.isEmpty()) { return List.of(); }
        return requests.findWithOpenProposalTo(providerIds).stream()
            .map(this::candidateView)
            .toList();
    }

    /** Richieste accettate dagli erogatori che l'utente risponde: il richiedente OPT non è visibile. */
    public List<AssignedRequestView> listAssignedToCandidate() {
        List<UUID> providerIds = answerableProviderIds(currentCandidate());
        if (providerIds.isEmpty()) { return List.of(); }
        return requests.findWithAcceptedProposalTo(providerIds).stream()
            .map(request -> assignedView(request, providerIds))
            .toList();
    }

    /** Proposte per pagina negli storici. */
    public static final int HISTORY_PAGE_SIZE = 25;
    /** Limite superiore prudenziale al numero di pagina dello storico, sotto la soglia di overflow JPA/SQL. */
    public static final int MAX_HISTORY_PAGE = 10_000;

    /** Pratiche Inviate in coda, contate a database: contatore del menu Banco. */
    public long countSubmittedForBanco() {
        requireRole(UserRole.OPERATORE_BANCO);
        return requests.countSubmittedForBanco();
    }

    /** Storico del Banco: proposte di tutte le pratiche con uno degli esiti indicati, dalla più recente, una pagina alla volta. */
    public ProposalHistoryPage listProposalHistoryForBanco(Collection<ProposalStatus> outcomes, int page) {
        requireRole(UserRole.OPERATORE_BANCO);
        int normalizedPage = Math.max(0, page);
        if (normalizedPage > MAX_HISTORY_PAGE) {
            return new ProposalHistoryPage(List.of(), normalizedPage, false);
        }
        return historyPage(requests.findResolvedProposalsForBanco(resolvedOnly(outcomes), normalizedPage, HISTORY_PAGE_SIZE), normalizedPage);
    }

    /** Storico del candidato che risponde: solo le proposte rivolte ai suoi erogatori, dalla più recente, una pagina alla volta. */
    public ProposalHistoryPage listProposalHistoryForCandidate(Collection<ProposalStatus> outcomes, int page) {
        List<UUID> providerIds = answerableProviderIds(currentCandidate());
        int normalizedPage = Math.max(0, page);
        if (providerIds.isEmpty() || normalizedPage > MAX_HISTORY_PAGE) {
            return new ProposalHistoryPage(List.of(), normalizedPage, false);
        }
        return historyPage(requests.findResolvedProposalsTo(providerIds, resolvedOnly(outcomes), normalizedPage, HISTORY_PAGE_SIZE), normalizedPage);
    }

    /** Lo storico non mostra mai proposte aperte, qualunque filtro arrivi dalla vista. */
    private static List<ProposalStatus> resolvedOnly(Collection<ProposalStatus> outcomes) {
        return outcomes.stream().filter(status -> status != ProposalStatus.PENDING).toList();
    }

    private ProposalHistoryPage historyPage(ResolvedProposalPage found, int page) {
        List<ProposalHistoryRow> rows = found.items().stream()
            .map(item -> historyRow(item.request(), item.proposal())).toList();
        return new ProposalHistoryPage(rows, page, found.hasNext() && page < MAX_HISTORY_PAGE);
    }

    /**
     * Esiti definitivi delle richieste dell'OPT, dal più recente. Nessun erogatore né candidato: la vista non li
     * legge nemmeno. La data è quella della decisione finale della richiesta, registrata anche per i rifiuti.
     */
    public List<OutcomeHistoryRow> listOutcomeHistoryForOpt() {
        return requests.findByOrganizationId(optOrganization()).stream()
            .filter(request -> request.getStatus() == RequestStatus.ACCETTATA
                || request.getStatus() == RequestStatus.RIFIUTATA)
            .map(request -> new OutcomeHistoryRow(request.getId(), RequestReference.format(request.getNumber()),
                measureNameOf(request), request.getStatus(), request.getResolvedAt()))
            .sorted(Comparator.comparing(OutcomeHistoryRow::decidedAt, Comparator.nullsLast(Comparator.<Instant>reverseOrder())))
            .toList();
    }

    private ProposalHistoryRow historyRow(ServiceRequest request, RequestProposal proposal) {
        return new ProposalHistoryRow(request.getId(), RequestReference.format(request.getNumber()),
            measureNameOf(request), providerNameOf(proposal.getProviderId()), proposal.getProposedAt(),
            proposal.getStatus(), proposal.getResolvedAt());
    }

    String providerNameOf(UUID providerId) {
        return providers.findById(providerId).map(ProviderView::displayName)
            .orElse("Erogatore non presente nell'elenco");
    }

    /**
     * Il candidato con account accetta la proposta aperta del suo erogatore, senza appuntamento: lo fissa poi il
     * Banco (US-42, criterio 1).
     */
    @Transactional
    public void acceptAsCandidate(UUID requestId, UUID proposalId) {
        CurrentUser user = currentCandidate();
        ServiceRequest request = requestOfCandidate(user, requestId, proposalId);
        applyChange(request, requestId, "ACCETTATA_DAL_CANDIDATO", AuditEventType.RICHIESTA_ACCETTATA, user.username(), current -> {
            current.recordAcceptance(proposalId);
            return proposalId;
        });
    }

    /** Il candidato con account rifiuta la proposta aperta che riguarda il suo erogatore. */
    @Transactional
    public void refuseAsCandidate(UUID requestId, UUID proposalId) {
        CurrentUser user = currentCandidate();
        ServiceRequest request = requestOfCandidate(user, requestId, proposalId);
        applyChange(request, requestId, "RIFIUTO_CANDIDATO", AuditEventType.RICHIESTA_RIFIUTATA_DA_EROGATORE, user.username(), current -> {
            current.recordProviderRefusal(proposalId);
            return proposalId;
        });
    }

    /**
     * Pratica con la proposta indicata rivolta a un erogatore dell'utente. Pratica assente, proposta di altri o
     * proposta inesistente danno la stessa risposta, 404, senza rivelare quale delle tre (US-36, criterio 7).
     */
    private ServiceRequest requestOfCandidate(CurrentUser user, UUID requestId, UUID proposalId) {
        List<UUID> providerIds = answerableProviderIds(user);
        ServiceRequest request = providerIds.isEmpty() ? null
            : requests.findByIdWithProposalsOf(requestId, providerIds).orElse(null);
        UUID providerId = request == null ? null : providerOf(request, proposalId).orElse(null);
        if (providerId == null || !providerIds.contains(providerId)) {
            LOG.warn("Risposta alla proposta negata: userId={}, requestId={}", user.userId(), requestId);
            throw new RequestNotFoundException();
        }
        return request;
    }

    /** Dati della richiesta per la pagina dell'appuntamento; usato anche da {@link AppointmentService}. */
    AppointmentTarget target(ServiceRequest request, UUID proposalId, UUID providerId) {
        return new AppointmentTarget(request.getId(), proposalId, RequestReference.format(request.getNumber()),
            measureNameOf(request), request.getRecipientType().getLabel(), request.getNote().getValue(),
            providerNameOf(providerId));
    }

    @Transactional
    public void rejectRequest(UUID id, String reason) {
        changeForBanco(id, "RIFIUTATA", AuditEventType.RICHIESTA_RIFIUTATA, request -> {
            UUID cancelledProposalId = request.getPendingProposalId();
            request.reject(reason);
            return cancelledProposalId;
        });
    }

    // Usato anche dall'API del modulo, con gli stessi vincoli delle pagine.
    Optional<ServiceRequest> findEntityForOpt(UUID id) {
        UUID organizationId = optOrganization();
        Optional<ServiceRequest> result = requests.findByIdAndOrganizationId(id, organizationId);
        if (result.isEmpty()) { audit("LETTURA_NEGATA_O_ASSENTE", id, null); }
        return result;
    }

    List<ServiceRequest> entitiesForOpt(UUID requestedOrganizationId) {
        UUID currentOrganizationId = optOrganization();
        if (!currentOrganizationId.equals(requestedOrganizationId)) {
            audit("ORGANIZZAZIONE_NEGATA", null, null);
            throw new AccessDeniedException("Accesso non consentito.");
        }
        return requests.findByOrganizationId(currentOrganizationId);
    }

    private UUID optOrganization() {
        CurrentUser user = requireRole(UserRole.OPERATORE_OPT);
        if (user.organizationId() == null) {
            throw new AccessDeniedException("Organizzazione obbligatoria.");
        }
        return user.organizationId();
    }

    CurrentUser requireRole(UserRole role) {
        CurrentUser user = identity.currentUser();
        if (user.role() != role) {
            LOG.warn("Accesso alle richieste negato: userId={}, ruoloRichiesto={}", user.userId(), role);
            throw new AccessDeniedException("Accesso non consentito.");
        }
        return user;
    }

    private UUID changeForBanco(UUID id, String event, AuditEventType auditType, Function<ServiceRequest, UUID> change) {
        CurrentUser user = requireRole(UserRole.OPERATORE_BANCO);
        ServiceRequest request = requests.findByIdForBanco(id)
            .orElseThrow(() -> new RequestNotFoundException());
        return applyChange(request, id, event, auditType, user.username(), change);
    }

    /** Stessa transizione e stessa notifica per il Banco e per il candidato con account. */
    private UUID applyChange(ServiceRequest request, UUID id, String event, AuditEventType auditType,
            String actor, Function<ServiceRequest, UUID> change) {
        UUID proposalId = change.apply(request);
        requests.save(request);
        if (request.getStatus() == RequestStatus.ACCETTATA || request.getStatus() == RequestStatus.RIFIUTATA) {
            notifications.save(OutcomeNotification.forRequest(request));
        }
        recordAudit(auditType, actor, id, request);
        audit(event, id, proposalId);
        return proposalId;
    }

    private void recordAudit(AuditEventType type, String actor, UUID requestId, ServiceRequest request) {
        auditEvents.record(type, actor, AuditTargetType.PRATICA,
                requestId.toString(), RequestReference.format(request.getNumber()));
    }

    /** Il Banco registra solo per il Centro PICUS: gli altri candidati rispondono dal proprio account. */
    private void requireBancoRecordsAnswer(ServiceRequest request, UUID proposalId) {
        // Solo la proposta aperta è una risposta da registrare: una risposta stale resta un conflitto di stato.
        if (!Objects.equals(proposalId, request.getPendingProposalId())) { return; }
        providerOf(request, proposalId)
            .flatMap(providers::findById)
            .filter(provider -> provider.organizationId() != null || provider.accountUserId() != null)
            .ifPresent(provider -> {
                throw new IllegalArgumentException("Questo candidato risponde dal proprio account.");
            });
    }

    private static Optional<UUID> providerOf(ServiceRequest request, UUID proposalId) {
        return request.getProposals().stream()
            .filter(proposal -> proposal.getId().equals(proposalId))
            .map(RequestProposal::getProviderId)
            .findFirst();
    }

    private CandidateProposalView candidateView(ServiceRequest request) {
        RequestProposal pending = request.getProposals().stream()
            .filter(proposal -> proposal.getId().equals(request.getPendingProposalId()))
            .findFirst().orElseThrow();
        return new CandidateProposalView(request.getId(), pending.getId(), measureNameOf(request),
            request.getRecipientType().getLabel(), request.getNote().getValue(), pending.getProposedAt(),
            providerNameOf(pending.getProviderId()));
    }

    AssignedRequestView assignedView(ServiceRequest request, Collection<UUID> providerIds) {
        RequestProposal accepted = request.getProposals().stream()
            .filter(proposal -> proposal.getStatus() == ProposalStatus.ACCEPTED
                && providerIds.contains(proposal.getProviderId()))
            .findFirst().orElseThrow();
        Instant now = Instant.now();
        AppointmentView current = request.getAppointment().map(AppointmentView::of).orElse(null);
        List<AppointmentView> pastNotHeld = request.getNotHeldAppointments().stream()
            .map(AppointmentView::of).toList();
        boolean canRecordOutcome = current != null && current.isAwaitingOutcomeAt(now);
        boolean awaitingFutureOutcome = current != null && current.isPendingOutcome() && !canRecordOutcome;
        return new AssignedRequestView(request.getId(), RequestReference.format(request.getNumber()),
            measureNameOf(request), request.getRecipientType().getLabel(), request.getNote().getValue(),
            providerNameOf(accepted.getProviderId()), accepted.getResolvedAt(),
            current, pastNotHeld, canRecordOutcome, awaitingFutureOutcome);
    }

    CurrentUser currentCandidate() {
        CurrentUser user = identity.currentUser();
        if (user.role() != UserRole.OPERATORE_OPT && user.role() != UserRole.OPERATORE_PAGATO_DAL_BANCO) {
            LOG.warn("Accesso alle proposte negato: userId={}, ruolo={}", user.userId(), user.role());
            throw new AccessDeniedException("Accesso non consentito.");
        }
        return user;
    }

    /** L'OPT risponde per la sua organizzazione, l'operatore per il suo utente. */
    List<UUID> answerableProviderIds(CurrentUser user) {
        UUID organizationId = user.role() == UserRole.OPERATORE_OPT ? user.organizationId() : null;
        UUID userId = user.role() == UserRole.OPERATORE_PAGATO_DAL_BANCO ? user.userId() : null;
        return providers.findProviderIdsAnsweredBy(userId, organizationId);
    }

    void audit(String event, UUID requestId, UUID proposalId) {
        // Mai contenuto della nota o motivazione nei log. Nessuna retention arbitraria.
        LOG.info("Evento richieste: evento={}, userId={}, requestId={}, proposalId={}",
            event, identity.currentUser().userId(), requestId, proposalId);
    }

    String measureNameOf(ServiceRequest request) {
        return catalog.findById(request.getMeasureId()).map(MeasureView::name)
            .orElse("Misura non presente nel catalogo");
    }

    private AcceptedProviderView acceptedProvider(ServiceRequest request) {
        if (request.getStatus() != RequestStatus.ACCETTATA) { return null; }
        return request.getProposals().stream()
            .filter(proposal -> proposal.getStatus() == ProposalStatus.ACCEPTED)
            .findFirst().flatMap(proposal -> providers.findById(proposal.getProviderId()))
            .map(provider -> new AcceptedProviderView(provider.displayName(), provider.type(), provider.municipality()))
            .orElse(null);
    }

    private RequestDetails details(ServiceRequest request) {
        return new RequestDetails(request.getId(), request.getMeasureId(), measureNameOf(request),
            request.getRecipientType(), request.getNote().getValue(), request.getStatus(), request.getCreatedAt(),
            request.getRejectionReason(), acceptedProvider(request), request.getNumber(),
            request.getAppointment().map(AppointmentView::of).orElse(null),
            request.getNotHeldAppointments().stream().map(AppointmentView::of).toList());
    }
}
