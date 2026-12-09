package picus.reporting.application;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.transaction.support.TransactionTemplate;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;
import picus.reporting.api.SectionOneAggregateView;
import picus.reporting.api.SectionOneCategoryCountView;
import picus.reporting.api.SectionOneMeasureAggregateView;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.SectionOneEntry;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReportRepository;
import picus.reporting.domain.SubmissionStatus;

/**
 * Casi d'uso per i dati quantitativi di Sezione 1 delle OPT (US-21, ADR-011):
 * compilazione in bozza, invio definitivo per trimestre lato OPT e consultazione aggregata lato Banco.
 *
 * <p>Bozza e invio aprono la propria transazione con {@code writes} invece di {@code @Transactional}: il conflitto con
 * un salvataggio concorrente può emergere anche al commit, e qui si vede solo quando la transazione è già chiusa.
 * Dopo il conflitto la consegna si rilegge in una transazione nuova ({@code rereads}) e si decide l'esito (#213).
 */
@Slf4j
@Service
public class SectionOneService {

    private static final ZoneId ROME_ZONE = ZoneId.of("Europe/Rome");

    private final SectionOneReportRepository reports;
    private final IdentityQueryService identity;
    private final OrganizationQueryService organizations;
    private final CatalogQueryService catalog;
    private final Clock clock;
    private final int submissionGraceDays;
    private final TransactionOperations writes;
    private final TransactionOperations rereads;

    @Autowired
    public SectionOneService(
            SectionOneReportRepository reports,
            IdentityQueryService identity,
            OrganizationQueryService organizations,
            CatalogQueryService catalog,
            ObjectProvider<Clock> clockProvider,
            @Value("${picus.reporting.submission-grace-days:7}") int submissionGraceDays,
            PlatformTransactionManager transactionManager) {
        this(reports, identity, organizations, catalog, clockProvider.getIfAvailable(() -> Clock.system(ROME_ZONE)),
                submissionGraceDays, new TransactionTemplate(transactionManager), rereadTemplate(transactionManager));
    }

    SectionOneService(
            SectionOneReportRepository reports,
            IdentityQueryService identity,
            OrganizationQueryService organizations,
            CatalogQueryService catalog) {
        this(reports, identity, organizations, catalog, Clock.system(ROME_ZONE));
    }

    SectionOneService(
            SectionOneReportRepository reports,
            IdentityQueryService identity,
            OrganizationQueryService organizations,
            CatalogQueryService catalog,
            Clock clock) {
        this(reports, identity, organizations, catalog, clock, OperatorQuarterlySheetService.DEFAULT_SUBMISSION_GRACE_DAYS);
    }

    SectionOneService(
            SectionOneReportRepository reports,
            IdentityQueryService identity,
            OrganizationQueryService organizations,
            CatalogQueryService catalog,
            Clock clock,
            int submissionGraceDays) {
        // Nei test di unità il repository è un mock: nessuna transazione da aprire.
        this(reports, identity, organizations, catalog, clock, submissionGraceDays,
                TransactionOperations.withoutTransaction(), TransactionOperations.withoutTransaction());
    }

    SectionOneService(
            SectionOneReportRepository reports,
            IdentityQueryService identity,
            OrganizationQueryService organizations,
            CatalogQueryService catalog,
            Clock clock,
            int submissionGraceDays,
            TransactionOperations writes,
            TransactionOperations rereads) {
        if (submissionGraceDays < 0) {
            throw new IllegalArgumentException("I giorni di tolleranza non possono essere negativi.");
        }
        this.submissionGraceDays = submissionGraceDays;
        this.reports = Objects.requireNonNull(reports, "Repository obbligatorio");
        this.identity = Objects.requireNonNull(identity, "IdentityQueryService obbligatorio");
        this.organizations = Objects.requireNonNull(organizations, "OrganizationQueryService obbligatorio");
        this.catalog = Objects.requireNonNull(catalog, "CatalogQueryService obbligatorio");
        this.clock = Objects.requireNonNull(clock, "Il clock è obbligatorio").withZone(ROME_ZONE);
        this.writes = Objects.requireNonNull(writes, "Le transazioni di scrittura sono obbligatorie");
        this.rereads = Objects.requireNonNull(rereads, "Le transazioni di rilettura sono obbligatorie");
    }

    /** Rilettura dopo un conflitto: sempre in una transazione nuova, anche se il chiamante ne ha già una. */
    private static TransactionTemplate rereadTemplate(PlatformTransactionManager transactionManager) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        template.setReadOnly(true);
        return template;
    }

    /**
     * Carica la matrice di Sezione 1 e lo storico per l'OPT autenticata sul trimestre indicato.
     *
     * @param quarter trimestre selezionato
     * @return vista per il form OPT
     */
    @Transactional(readOnly = true)
    public SectionOneReportView loadForCurrentOpt(ReportingQuarter quarter) {
        Objects.requireNonNull(quarter, "Il trimestre è obbligatorio");
        CurrentUser user = requireOpt();
        UUID organizationId = user.organizationId();

        Optional<SectionOneReport> current = reports.findByOrganizationIdAndQuarter(organizationId, quarter);
        Map<UUID, Map<RecipientCategory, Long>> counts = new HashMap<>();
        current.ifPresent(report -> {
            for (SectionOneEntry entry : report.getEntries()) {
                counts.computeIfAbsent(entry.getMeasureId(), ignored -> new EnumMap<>(RecipientCategory.class))
                        .put(entry.getCategory(), (long) entry.getPeopleCount());
            }
        });

        boolean fillMissingWithZero = current.map(SectionOneReport::isSubmitted).orElse(false);
        List<SectionOneMeasureRowView> rows = buildMeasureRows(counts, fillMissingWithZero);
        List<SectionOneHistoryItemView> history = reports.findByOrganizationIdOrderByQuarterDesc(organizationId).stream()
                .map(r -> new SectionOneHistoryItemView(
                        r.getQuarter().code(),
                        r.getQuarter().label(),
                        displayStatus(r.getStatus(), r.getQuarter()),
                        r.getUpdatedAt(),
                        r.getSubmittedAt(),
                        r.isSubmittedLate(submissionGraceDays)))
                .toList();

        String organizationName = organizations.findById(organizationId)
                .map(OrganizationView::name)
                .orElse("OPT");
        SectionOneDisplayStatus status = displayStatus(
                current.map(SectionOneReport::getStatus).orElse(null), quarter);

        ReportingQuarter currentQuarter = currentQuarter();
        return new SectionOneReportView(
                organizationName,
                quarter.code(),
                quarter.label(),
                quarter.submissionDeadline(submissionGraceDays),
                status,
                current.map(SectionOneReport::getUpdatedAt).orElse(null),
                current.map(SectionOneReport::getSubmittedAt).orElse(null),
                current.map(r -> r.isSubmittedLate(submissionGraceDays)).orElse(false),
                rows,
                history,
                quarter.isClosedAt(currentQuarter),
                quarter.isFutureAt(currentQuarter));
    }

    /**
     * Salva o aggiorna la bozza di Sezione 1 dell'OPT autenticata per il trimestre indicato.
     *
     * @param command trimestre e conteggi per misura/categoria
     * @return identificativo della dichiarazione salvata
     * @throws SectionOneConflictException se nel frattempo un altro salvataggio ha cambiato la stessa consegna
     */
    public UUID saveDraftForCurrentOpt(SaveSectionOneCommand command) {
        Objects.requireNonNull(command, "Il comando è obbligatorio");
        Objects.requireNonNull(command.quarter(), "Il trimestre è obbligatorio");
        CurrentUser user = requireOpt();
        UUID organizationId = user.organizationId();
        if (command.quarter().isFutureAt(currentQuarter())) {
            throw new IllegalArgumentException(
                    "Non è possibile salvare i dati quantitativi per un trimestre futuro ("
                            + command.quarter().label() + ").");
        }

        ValidatedCounts validated = validateAndFlattenCounts(command.countsByMeasure());
        Map<SectionOneReport.MeasureCategoryKey, Integer> flattened = validated.flattened();
        Instant now = now();

        try {
            return writes.execute(status -> {
                SectionOneReport report = reports.findByOrganizationIdAndQuarter(organizationId, command.quarter())
                        .map(existing -> {
                            existing.updateDraft(flattened, user.userId(), now);
                            return existing;
                        })
                        .orElseGet(() -> SectionOneReport.draft(
                                organizationId, command.quarter(), flattened, user.userId(), now));
                return reports.save(report).getId();
            });
        } catch (OptimisticLockingFailureException | DataIntegrityViolationException conflict) {
            throw concurrentUpdate(conflict);
        }
    }

    /**
     * Conferma e invia definitivamente i conteggi di Sezione 1 dell'OPT autenticata per il trimestre indicato
     * (solo a trimestre chiuso, ipotesi ADR-011).
     * Un doppio invio con gli stessi dati è idempotente; un tentativo con conteggi diversi è rifiutato.
     *
     * <p>Se un invio concorrente arriva prima, la consegna si rilegge dopo il conflitto: con gli stessi conteggi
     * l'esito è «già inviata», con conteggi diversi l'invio è rifiutato come un invio successivo alla consegna.
     *
     * @param command trimestre e conteggi da confermare
     * @return esito dell'invio
     * @throws SectionOneConflictException se un salvataggio concorrente ha cambiato la consegna e questo invio non vale
     */
    public SubmitSectionOneResult submitForCurrentOpt(SaveSectionOneCommand command) {
        Objects.requireNonNull(command, "Il comando è obbligatorio");
        Objects.requireNonNull(command.quarter(), "Il trimestre è obbligatorio");
        CurrentUser user = requireOpt();
        UUID organizationId = user.organizationId();
        if (!command.quarter().isClosedAt(currentQuarter())) {
            throw new IllegalStateException(
                    "L'invio definitivo è consentito solo al termine del trimestre: "
                            + command.quarter().label() + " non è ancora chiuso.");
        }

        ValidatedCounts validated = validateAndFlattenCounts(command.countsByMeasure());
        Map<SectionOneReport.MeasureCategoryKey, Integer> flattened = validated.flattened();
        Instant now = now();

        try {
            return writes.execute(status -> submit(user, command.quarter(), validated, now));
        } catch (OptimisticLockingFailureException | DataIntegrityViolationException conflict) {
            // La transazione dell'invio è chiusa: la consegna si rilegge in una nuova.
            return rereads.execute(status -> outcomeAfterSubmitConflict(organizationId, command.quarter(), flattened, conflict));
        }
    }

    private SubmitSectionOneResult submit(CurrentUser user, ReportingQuarter quarter, ValidatedCounts validated, Instant now) {
        UUID organizationId = user.organizationId();
        Map<SectionOneReport.MeasureCategoryKey, Integer> flattened = validated.flattened();
        Optional<SectionOneReport> existingOpt =
                reports.findByOrganizationIdAndQuarter(organizationId, quarter);
        if (existingOpt.isPresent()) {
            SectionOneReport existing = existingOpt.get();
            if (!existing.submit(flattened, user.userId(), now, validated.measureNames()::get)) {
                return new SubmitSectionOneResult(existing.getId(), false);
            }
            SectionOneReport saved = reports.save(existing);
            log.info("Sezione 1 inviata: organizationId={}, quarter={}, accountId={}",
                    organizationId, quarter.code(), user.userId());
            return new SubmitSectionOneResult(saved.getId(), true);
        }

        SectionOneReport created = SectionOneReport.draft(
                organizationId, quarter, flattened, user.userId(), now);
        created.submit(flattened, user.userId(), now, validated.measureNames()::get);
        SectionOneReport saved = reports.save(created);
        log.info("Sezione 1 inviata: organizationId={}, quarter={}, accountId={}",
                organizationId, quarter.code(), user.userId());
        return new SubmitSectionOneResult(saved.getId(), true);
    }

    /**
     * Esito di un invio battuto da un salvataggio concorrente. Se l'altro ha inviato gli stessi conteggi, questo è
     * un invio ripetuto; se ne ha inviati altri, la consegna non si modifica; altrimenti è un conflitto su una bozza.
     */
    private SubmitSectionOneResult outcomeAfterSubmitConflict(UUID organizationId, ReportingQuarter quarter,
            Map<SectionOneReport.MeasureCategoryKey, Integer> flattened, RuntimeException conflict) {
        Optional<SectionOneReport> saved = reports.findByOrganizationIdAndQuarter(organizationId, quarter);
        if (saved.isEmpty() || !saved.get().isSubmitted()) {
            throw concurrentUpdate(conflict);
        }
        if (saved.get().isSubmittedWith(flattened)) {
            return new SubmitSectionOneResult(saved.get().getId(), false);
        }
        throw new SectionOneConflictException("La consegna dei dati quantitativi del " + quarter.label()
                + " è già stata inviata e non può essere modificata. I nuovi conteggi non sono stati salvati.", conflict);
    }

    private static SectionOneConflictException concurrentUpdate(RuntimeException conflict) {
        return new SectionOneConflictException("Aggiornamento simultaneo rilevato. Verifica i dati e riprova.", conflict);
    }

    /**
     * Restituisce al Banco gli aggregati trimestrali (solo consegne {@code Inviata}) e lo stato per ogni OPT.
     *
     * @param quarter trimestre selezionato
     * @return riepilogo per il Banco
     */
    @Transactional(readOnly = true)
    public SectionOneBancoOverview overviewForBanco(ReportingQuarter quarter) {
        Objects.requireNonNull(quarter, "Il trimestre è obbligatorio");
        requireBanco();

        Map<UUID, SectionOneReport> reportsByOrg = reports.findByQuarter(quarter).stream()
                .collect(Collectors.toMap(SectionOneReport::getOrganizationId, r -> r, (a, b) -> a));

        Map<RecipientCategory, Long> totalsByCategory = zeroCategoryMap();
        reportsByOrg.values().stream()
                .filter(SectionOneReport::isSubmitted)
                .flatMap(report -> report.getEntries().stream())
                .forEach(entry -> totalsByCategory.merge(entry.getCategory(), (long) entry.getPeopleCount(), Long::sum));

        List<SectionOneMeasureRowView> aggregatedRows = aggregatedRows(reportsByOrg.values());

        List<OrganizationView> allOpts = organizations.findAllOpts().stream()
                .sorted(Comparator.comparing(OrganizationView::name, String.CASE_INSENSITIVE_ORDER))
                .toList();

        int submitted = 0;
        int lateSubmitted = 0;
        int draft = 0;
        int missing = 0;
        int expired = 0;
        List<SectionOneOptStatusView> optStatuses = new ArrayList<>(allOpts.size());
        for (OrganizationView org : allOpts) {
            SectionOneReport report = reportsByOrg.get(org.id());
            SectionOneDisplayStatus status = displayStatus(report == null ? null : report.getStatus(), quarter);
            boolean late = report != null && report.isSubmittedLate(submissionGraceDays);
            switch (status) {
                case SUBMITTED -> {
                    submitted++;
                    if (late) {
                        lateSubmitted++;
                    }
                }
                case DRAFT -> draft++;
                case EXPIRED -> expired++;
                case MISSING -> missing++;
            }
            optStatuses.add(new SectionOneOptStatusView(
                    org.id(),
                    org.name(),
                    org.municipality(),
                    status,
                    report == null ? null : report.getUpdatedAt(),
                    report == null ? null : report.getSubmittedAt(),
                    late));
        }

        return new SectionOneBancoOverview(
                quarter.code(),
                quarter.label(),
                quarter.submissionDeadline(submissionGraceDays),
                allOpts.size(),
                submitted,
                lateSubmitted,
                draft,
                missing,
                expired,
                aggregatedRows,
                Map.copyOf(totalsByCategory),
                List.copyOf(optStatuses));
    }

    /**
     * Espone i dati aggregati di Sezione 1 nel formato del contratto pubblico {@code reporting.api}.
     *
     * @param quarter trimestre selezionato
     * @return riepilogo aggregato immutabile
     */
    @Transactional(readOnly = true)
    public SectionOneAggregateView aggregateForApi(ReportingQuarter quarter) {
        Objects.requireNonNull(quarter, "Il trimestre è obbligatorio");
        requireBanco();
        return aggregateOf(quarter, reports.findByQuarter(quarter));
    }

    /**
     * Aggrega per misura e categoria le sole consegne inviate tra quelle indicate, senza rileggere il repository:
     * chi ha già letto le consegne del trimestre ottiene un aggregato coerente con la propria lettura (US-17).
     *
     * @param quarter trimestre delle consegne
     * @param quarterReports consegne del trimestre, in qualunque stato
     * @return riepilogo aggregato immutabile
     */
    SectionOneAggregateView aggregateOf(ReportingQuarter quarter, Collection<SectionOneReport> quarterReports) {
        List<SectionOneMeasureAggregateView> measures = aggregatedRows(quarterReports).stream()
                .map(row -> new SectionOneMeasureAggregateView(
                        row.measureId(),
                        row.measureName(),
                        java.util.Arrays.stream(RecipientCategory.values())
                                .map(cat -> new SectionOneCategoryCountView(
                                        cat.name(),
                                        cat.getLabel(),
                                        row.countsByCategory().getOrDefault(cat, 0L)))
                                .toList()))
                .toList();
        return new SectionOneAggregateView(
                quarter.code(),
                quarter.label(),
                (int) quarterReports.stream().filter(SectionOneReport::isSubmitted).count(),
                measures);
    }

    private List<SectionOneMeasureRowView> aggregatedRows(Collection<SectionOneReport> quarterReports) {
        Map<UUID, Map<RecipientCategory, Long>> sumsByMeasure = new HashMap<>();
        quarterReports.stream()
                .filter(SectionOneReport::isSubmitted)
                .flatMap(report -> report.getEntries().stream())
                .forEach(entry -> sumsByMeasure
                        .computeIfAbsent(entry.getMeasureId(), ignored -> new EnumMap<>(RecipientCategory.class))
                        .merge(entry.getCategory(), (long) entry.getPeopleCount(), Long::sum));
        return buildMeasureRows(sumsByMeasure, true);
    }

    private List<SectionOneMeasureRowView> buildMeasureRows(
            Map<UUID, Map<RecipientCategory, Long>> countsByMeasure,
            boolean fillMissingWithZero) {
        List<MeasureView> activeMeasures = catalog.activeMeasures();
        Map<UUID, String> measureNames = new LinkedHashMap<>();
        for (MeasureView measure : activeMeasures) {
            measureNames.put(measure.id(), measure.name());
        }
        // Eventuali misure disattivate dopo l'inserimento restano visibili per non perdere i dati già registrati.
        Set<UUID> extraIds = new LinkedHashSet<>(countsByMeasure.keySet());
        extraIds.removeAll(measureNames.keySet());
        extraIds.stream()
                .sorted(Comparator.comparing(id -> resolveMeasureName(id), String.CASE_INSENSITIVE_ORDER))
                .forEach(id -> measureNames.put(id, resolveMeasureName(id)));

        List<SectionOneMeasureRowView> rows = new ArrayList<>(measureNames.size());
        for (Map.Entry<UUID, String> entry : measureNames.entrySet()) {
            Map<RecipientCategory, Long> source = countsByMeasure.getOrDefault(entry.getKey(), Map.of());
            Map<RecipientCategory, Long> rowCounts;
            if (fillMissingWithZero) {
                Map<RecipientCategory, Long> fullCounts = new EnumMap<>(RecipientCategory.class);
                for (RecipientCategory category : RecipientCategory.values()) {
                    fullCounts.put(category, source.getOrDefault(category, 0L));
                }
                rowCounts = Map.copyOf(fullCounts);
            } else {
                // In bozza restano solo i valori salvati (compresi gli zeri espliciti); le celle mai compilate restano assenti.
                rowCounts = Map.copyOf(source);
            }
            rows.add(new SectionOneMeasureRowView(entry.getKey(), entry.getValue(), rowCounts));
        }
        return List.copyOf(rows);
    }

    private String resolveMeasureName(UUID measureId) {
        return catalog.findById(measureId)
                .map(MeasureView::name)
                .orElse("Misura non presente nel catalogo");
    }

    private ValidatedCounts validateAndFlattenCounts(
            Map<UUID, Map<RecipientCategory, Integer>> countsByMeasure) {
        if (countsByMeasure == null || countsByMeasure.isEmpty()) {
            return new ValidatedCounts(Map.of(), Map.of());
        }
        Map<UUID, String> activeMeasureNames = catalog.activeMeasures().stream()
                .collect(Collectors.toMap(MeasureView::id, MeasureView::name, (a, b) -> a));
        Map<SectionOneReport.MeasureCategoryKey, Integer> flattened = new HashMap<>();
        for (Map.Entry<UUID, Map<RecipientCategory, Integer>> measureEntry : countsByMeasure.entrySet()) {
            UUID measureId = Objects.requireNonNull(measureEntry.getKey(), "Misura obbligatoria");
            Map<RecipientCategory, Integer> byCategory = measureEntry.getValue();
            if (byCategory == null) {
                continue;
            }
            for (Map.Entry<RecipientCategory, Integer> catEntry : byCategory.entrySet()) {
                RecipientCategory category = Objects.requireNonNull(catEntry.getKey(), "Categoria obbligatoria");
                if (catEntry.getValue() == null) {
                    continue; // campo vuoto: il gruppo resta non compilato
                }
                int count = catEntry.getValue();
                if (count < 0 || count > SectionOneEntry.MAX_COUNT) {
                    throw new IllegalArgumentException(
                            "Il conteggio deve essere compreso tra 0 e " + SectionOneEntry.MAX_COUNT + ".");
                }
                if (count > 0 && !activeMeasureNames.containsKey(measureId)) {
                    throw new IllegalArgumentException("Misura non attiva o inesistente nel catalogo.");
                }
                // Lo zero esplicito resta sia in bozza (per distinguerlo dai campi vuoti al ricaricamento) sia nella quadratura all'invio.
                if (activeMeasureNames.containsKey(measureId)) {
                    flattened.put(new SectionOneReport.MeasureCategoryKey(measureId, category), count);
                }
            }
        }
        return new ValidatedCounts(Map.copyOf(flattened), Map.copyOf(activeMeasureNames));
    }

    private record ValidatedCounts(
            Map<SectionOneReport.MeasureCategoryKey, Integer> flattened,
            Map<UUID, String> measureNames) {
    }

    private static Map<RecipientCategory, Long> zeroCategoryMap() {
        Map<RecipientCategory, Long> map = new EnumMap<>(RecipientCategory.class);
        for (RecipientCategory category : RecipientCategory.values()) {
            map.put(category, 0L);
        }
        return map;
    }

    private SectionOneDisplayStatus displayStatus(SubmissionStatus status, ReportingQuarter quarter) {
        return SectionOneDisplayStatus.of(status, LocalDate.now(clock).isAfter(quarter.submissionDeadline(submissionGraceDays)));
    }

    /**
     * Restituisce il trimestre corrente calcolato sul {@link Clock} configurato nel servizio.
     *
     * @return trimestre corrente
     */
    public ReportingQuarter currentQuarter() {
        return ReportingQuarter.of(LocalDate.now(clock));
    }

    private Instant now() {
        return Instant.now(clock);
    }

    private CurrentUser requireOpt() {
        CurrentUser user = identity.currentUser();
        if (user.role() != UserRole.OPERATORE_OPT || user.organizationId() == null) {
            log.warn("Accesso Sezione 1 OPT negato: userId={}, ruolo={}", user.userId(), user.role());
            throw new AccessDeniedException("Operazione consentita solo a un Operatore OPT.");
        }
        return user;
    }

    private void requireBanco() {
        CurrentUser user = identity.currentUser();
        if (user.role() != UserRole.OPERATORE_BANCO) {
            log.warn("Accesso consultazione Sezione 1 Banco negato: userId={}, ruolo={}", user.userId(), user.role());
            throw new AccessDeniedException("Operazione consentita solo all'Operatore del Banco.");
        }
    }
}
