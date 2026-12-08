package picus.reporting.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.OperatorAccountView;
import picus.identity.api.OperatorContactView;
import picus.identity.api.OperatorType;
import picus.identity.api.UserRole;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.SubmissionStatus;

/**
 * Casi d'uso per la scheda di monitoraggio trimestrale degli Operatori pagati dal Banco (US-15, US-16, ADR-011):
 * compilazione in bozza, firma e invio definitivo lato operatore e consultazione controllata lato Banco.
 */
@Slf4j
@Service
public class OperatorQuarterlySheetService {

    /** Finestra indicativa di consegna dopo la chiusura del trimestre (settimana di consegna, ADR-011). */
    public static final int DEFAULT_SUBMISSION_GRACE_DAYS = 7;
    private static final ZoneId ROME_ZONE = ZoneId.of("Europe/Rome");

    private final OperatorQuarterlySheetRepository sheets;
    private final IdentityQueryService identity;
    private final Clock clock;
    private final int submissionGraceDays;

    @Autowired
    public OperatorQuarterlySheetService(
            OperatorQuarterlySheetRepository sheets,
            IdentityQueryService identity,
            ObjectProvider<Clock> clockProvider,
            @Value("${picus.reporting.submission-grace-days:7}") int submissionGraceDays) {
        this(sheets, identity, clockProvider.getIfAvailable(() -> Clock.system(ROME_ZONE)), submissionGraceDays);
    }

    OperatorQuarterlySheetService(
            OperatorQuarterlySheetRepository sheets,
            IdentityQueryService identity,
            int submissionGraceDays) {
        this(sheets, identity, Clock.system(ROME_ZONE), submissionGraceDays);
    }

    OperatorQuarterlySheetService(
            OperatorQuarterlySheetRepository sheets,
            IdentityQueryService identity,
            Clock clock,
            int submissionGraceDays) {
        this.sheets = Objects.requireNonNull(sheets, "Repository obbligatorio");
        this.identity = Objects.requireNonNull(identity, "IdentityQueryService obbligatorio");
        this.clock = Objects.requireNonNull(clock, "Il clock è obbligatorio").withZone(ROME_ZONE);
        if (submissionGraceDays < 0) {
            throw new IllegalArgumentException("I giorni di tolleranza non possono essere negativi.");
        }
        this.submissionGraceDays = submissionGraceDays;
    }

    /**
     * Carica la scheda trimestrale e lo storico personale per l'Operatore pagato dal Banco autenticato.
     *
     * @param quarter trimestre selezionato
     * @return vista completa per il form dell'operatore
     */
    @Transactional(readOnly = true)
    public OperatorQuarterlySheetView loadForCurrentOperator(ReportingQuarter quarter) {
        Objects.requireNonNull(quarter, "Il trimestre è obbligatorio");
        CurrentUser user = requirePaidOperator();
        UUID accountId = user.userId();

        Optional<OperatorAccountView> operatorOpt = identity.currentOperator();
        String displayName = operatorOpt.map(OperatorAccountView::displayName).orElse(user.username());
        String roleTypeLabel = operatorOpt.map(OperatorAccountView::operatorType).orElse("Interno");
        OperatorType operatorType = operatorOpt
                .map(OperatorAccountView::type)
                .orElse(OperatorType.INTERNO);

        Optional<OperatorQuarterlySheet> current = sheets.findByOperatorAccountIdAndQuarter(accountId, quarter);
        OperatorSheetContent content = current
                .map(OperatorQuarterlySheet::toContent)
                .orElseGet(() -> emptyContent(defaultEmploymentType(operatorType)));

        List<OperatorQuarterlySheetHistoryItemView> history =
                sheets.findByOperatorAccountIdOrderByQuarterDesc(accountId).stream()
                        .map(s -> new OperatorQuarterlySheetHistoryItemView(
                                s.getQuarter().code(),
                                s.getQuarter().label(),
                                displayStatus(s.getStatus(), s.getQuarter()),
                                s.getUpdatedAt(),
                                s.getSubmittedAt(),
                                s.isSubmittedLate(submissionGraceDays)))
                        .toList();

        SectionOneDisplayStatus status = displayStatus(
                current.map(OperatorQuarterlySheet::getStatus).orElse(null), quarter);

        ReportingQuarter currentQuarter = currentQuarter();
        LocalDate deadline = quarter.submissionDeadline(submissionGraceDays);
        boolean futureQuarter = quarter.isFutureAt(currentQuarter);
        boolean closedQuarter = quarter.isClosedAt(currentQuarter);
        boolean editable = !futureQuarter && status != SectionOneDisplayStatus.SUBMITTED;
        boolean submittable = closedQuarter && status != SectionOneDisplayStatus.SUBMITTED;

        return new OperatorQuarterlySheetView(
                current.map(OperatorQuarterlySheet::getId).orElse(null),
                user.username(),
                displayName,
                roleTypeLabel,
                quarter.code(),
                quarter.label(),
                deadline,
                today().isAfter(deadline),
                status,
                current.map(OperatorQuarterlySheet::getUpdatedAt).orElse(null),
                current.map(OperatorQuarterlySheet::getSubmittedAt).orElse(null),
                current.map(OperatorQuarterlySheet::getSignedAt).orElse(null),
                current.map(s -> s.isSubmittedLate(submissionGraceDays)).orElse(false),
                content,
                current.map(OperatorQuarterlySheet::estimatedTotalGrossCost).orElse(null),
                history,
                editable,
                submittable,
                futureQuarter);
    }

    /**
     * Salva o aggiorna la bozza privata della scheda trimestrale per l'operatore autenticato.
     *
     * @param command trimestre e dati della scheda
     * @return identificativo della scheda salvata
     */
    @Transactional
    public UUID saveDraftForCurrentOperator(SaveOperatorQuarterlySheetCommand command) {
        Objects.requireNonNull(command, "Il comando è obbligatorio");
        CurrentUser user = requirePaidOperator();
        ReportingQuarter quarter = command.quarter();
        if (quarter.isFutureAt(currentQuarter())) {
            throw new IllegalArgumentException(
                    "Non è possibile compilare la scheda trimestrale per un trimestre futuro ("
                            + quarter.label() + ").");
        }

        Instant now = now();
        LocalDate today = today();
        UUID accountId = user.userId();

        OperatorQuarterlySheet sheet = sheets.findByOperatorAccountIdAndQuarter(accountId, quarter)
                .map(existing -> {
                    existing.updateDraft(command.content(), accountId, now, today);
                    return existing;
                })
                .orElseGet(() -> OperatorQuarterlySheet.draft(
                        accountId, quarter, command.content(), accountId, now, today));

        return sheets.save(sheet).getId();
    }

    /**
     * Firma e invia definitivamente la scheda trimestrale dell'operatore al Banco (solo a trimestre chiuso).
     * Un doppio invio con gli stessi dati è idempotente; un tentativo con dati diversi è rifiutato.
     *
     * @param command trimestre e dati completi firmati
     * @return esito dell'invio
     */
    @Transactional
    public SubmitOperatorQuarterlySheetResult submitForCurrentOperator(SaveOperatorQuarterlySheetCommand command) {
        Objects.requireNonNull(command, "Il comando è obbligatorio");
        CurrentUser user = requirePaidOperator();
        ReportingQuarter quarter = command.quarter();
        if (!quarter.isClosedAt(currentQuarter())) {
            throw new IllegalStateException(
                    "L'invio definitivo della scheda è consentito solo al termine del trimestre: "
                            + quarter.label() + " non è ancora chiuso.");
        }

        Instant now = now();
        LocalDate today = today();
        UUID accountId = user.userId();

        Optional<OperatorQuarterlySheet> existingOpt =
                sheets.findByOperatorAccountIdAndQuarter(accountId, quarter);
        if (existingOpt.isPresent()) {
            OperatorQuarterlySheet existing = existingOpt.get();
            if (!existing.submit(command.content(), accountId, now, today)) {
                return new SubmitOperatorQuarterlySheetResult(
                        existing.getId(), false, existing.isSubmittedLate(submissionGraceDays));
            }
            OperatorQuarterlySheet saved = sheets.save(existing);
            boolean late = saved.isSubmittedLate(submissionGraceDays);
            log.info("Scheda trimestrale inviata: sheetId={}, accountId={}, quarter={}, oltreScadenza={}",
                    saved.getId(), accountId, quarter.code(), late);
            return new SubmitOperatorQuarterlySheetResult(saved.getId(), true, late);
        }

        OperatorQuarterlySheet created = OperatorQuarterlySheet.draft(
                accountId, quarter, command.content(), accountId, now, today);
        created.submit(command.content(), accountId, now, today);
        OperatorQuarterlySheet saved = sheets.save(created);
        boolean late = saved.isSubmittedLate(submissionGraceDays);
        log.info("Scheda trimestrale inviata: sheetId={}, accountId={}, quarter={}, oltreScadenza={}",
                saved.getId(), accountId, quarter.code(), late);
        return new SubmitOperatorQuarterlySheetResult(saved.getId(), true, late);
    }

    /**
     * Restituisce al Banco lo stato di consegna delle schede per tutti gli operatori attesi
     * e i totali aggregati calcolati sulle sole schede {@code Inviata}.
     *
     * @param quarter trimestre selezionato
     * @return riepilogo per il Banco
     */
    @Transactional(readOnly = true)
    public BancoOperatorSheetsOverview overviewForBanco(ReportingQuarter quarter) {
        Objects.requireNonNull(quarter, "Il trimestre è obbligatorio");
        requireBanco();

        Map<UUID, OperatorQuarterlySheet> sheetsByOperator = sheets.findByQuarter(quarter).stream()
                .collect(Collectors.toMap(
                        OperatorQuarterlySheet::getOperatorAccountId,
                        s -> s,
                        (a, b) -> a));

        Map<UUID, OperatorAccountView> activeOperators = new LinkedHashMap<>();
        identity.findActiveOperators().stream()
                .sorted(Comparator.comparing(OperatorAccountView::displayName, String.CASE_INSENSITIVE_ORDER))
                .forEach(op -> activeOperators.put(op.id(), op));

        List<OperatorQuarterlySheetStatusRowView> rows = new ArrayList<>();
        int submitted = 0;
        int lateSubmitted = 0;
        int draft = 0;
        int missing = 0;
        int expired = 0;
        BigDecimal totalHours = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalCost = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        long totalHouseholds = 0L;
        long totalBeneficiaries = 0L;
        long totalDirectAccess = 0L;
        Map<RecipientCategory, Long> totalsByCategory = zeroCategoryMap();

        for (OperatorAccountView op : activeOperators.values()) {
            OperatorQuarterlySheet sheet = sheetsByOperator.get(op.id());
            OperatorQuarterlySheetStatusRowView row = toStatusRow(
                    op.id(), op.username(), op.displayName(), op.operatorType(), true, quarter, sheet);
            rows.add(row);
            if (row.status() == SectionOneDisplayStatus.SUBMITTED) {
                submitted++;
                if (row.submittedLate()) {
                    lateSubmitted++;
                }
            } else if (row.status() == SectionOneDisplayStatus.DRAFT) {
                draft++;
            } else if (row.status() == SectionOneDisplayStatus.EXPIRED) {
                expired++;
            } else {
                missing++;
            }
        }

        // Conserva la visibilità delle schede già inviate anche se l'account è stato revocato dopo l'invio (ADR-007).
        // I contatori di consegna (expected, submitted, lateSubmitted, draft, missing) riguardano i soli operatori attivi.
        for (OperatorQuarterlySheet sheet : sheetsByOperator.values()) {
            if (!sheet.isSubmitted()) {
                continue;
            }
            if (!activeOperators.containsKey(sheet.getOperatorAccountId())) {
                Optional<OperatorContactView> contact = identity.findOperatorContact(sheet.getOperatorAccountId());
                String displayName = contact.map(OperatorContactView::fullName)
                        .orElseGet(() -> fallbackFullName(sheet));
                String typeLabel = contact.map(OperatorContactView::typeLabel)
                        .orElseGet(() -> sheet.getOperatorType() == null ? "—" : sheet.getOperatorType().getLabel());
                rows.add(toStatusRow(
                        sheet.getOperatorAccountId(),
                        "account-disattivato",
                        displayName,
                        typeLabel,
                        false,
                        quarter,
                        sheet));
            }

            if (sheet.getHoursWorked() != null) {
                totalHours = totalHours.add(sheet.getHoursWorked());
            }
            BigDecimal sheetCost = sheet.estimatedTotalGrossCost();
            if (sheetCost != null) {
                totalCost = totalCost.add(sheetCost);
            }
            if (sheet.getAssistedHouseholdsCount() != null) {
                totalHouseholds += sheet.getAssistedHouseholdsCount();
            }
            if (sheet.getTotalBeneficiariesCount() != null) {
                totalBeneficiaries += sheet.getTotalBeneficiariesCount();
            }
            if (sheet.getDirectAccessCount() != null) {
                totalDirectAccess += sheet.getDirectAccessCount();
            }
            for (RecipientCategory category : RecipientCategory.values()) {
                totalsByCategory.merge(category, (long) sheet.countFor(category), Long::sum);
            }
        }

        return new BancoOperatorSheetsOverview(
                quarter.code(),
                quarter.label(),
                quarter.submissionDeadline(submissionGraceDays),
                activeOperators.size(),
                submitted,
                lateSubmitted,
                draft,
                missing,
                expired,
                totalHours,
                totalCost,
                totalHouseholds,
                totalBeneficiaries,
                totalDirectAccess,
                Map.copyOf(totalsByCategory),
                List.copyOf(rows));
    }

    /**
     * Restituisce al Banco il dettaglio completo di una scheda trimestrale inviata (US-15, US-16, QS-04).
     * Le schede ancora in bozza non sono esposte e producono un {@link Optional#empty()}.
     *
     * @param sheetId identificativo della scheda
     * @return dettaglio della scheda se esistente e già inviata
     */
    @Transactional(readOnly = true)
    public Optional<BancoOperatorSheetDetailView> detailForBanco(UUID sheetId) {
        Objects.requireNonNull(sheetId, "Identificativo scheda obbligatorio");
        requireBanco();

        return sheets.findById(sheetId)
                .filter(OperatorQuarterlySheet::isSubmitted)
                .map(sheet -> {
                    Optional<OperatorContactView> contact =
                            identity.findOperatorContact(sheet.getOperatorAccountId());
                    String displayName = contact.map(OperatorContactView::fullName)
                            .orElseGet(() -> fallbackFullName(sheet));
                    String email = contact.map(OperatorContactView::email).orElse(null);
                    String phone = contact.map(OperatorContactView::phone).orElse(null);
                    String username = contact
                            .filter(OperatorContactView::active)
                            .map(OperatorContactView::username)
                            .filter(u -> !u.isBlank())
                            .orElse("account-disattivato");

                    return new BancoOperatorSheetDetailView(
                            sheet.getId(),
                            sheet.getOperatorAccountId(),
                            username,
                            displayName,
                            email,
                            phone,
                            sheet.getQuarter().code(),
                            sheet.getQuarter().label(),
                            sheet.getQuarter().submissionDeadline(submissionGraceDays),
                            sheet.isSubmittedLate(submissionGraceDays),
                            sheet.getUpdatedAt(),
                            sheet.getSubmittedAt(),
                            sheet.getSignedAt(),
                            sheet.toContent(),
                            sheet.estimatedTotalGrossCost(),
                            sheet.isAnonymized(),
                            sheet.getMinisterSubmittedAt());
                });
    }

    /**
     * Registra la data effettiva in cui il Banco ha consegnato la scheda al portale ministeriale.
     *
     * @param sheetId identificativo della scheda
     * @param submittedOn data della consegna esterna
     */
    @Transactional
    public void recordMinisterSubmission(UUID sheetId, LocalDate submittedOn) {
        Objects.requireNonNull(sheetId, "Identificativo scheda obbligatorio");
        Objects.requireNonNull(submittedOn, "La data della consegna al Ministero è obbligatoria");
        requireBanco();
        if (submittedOn.isAfter(today())) {
            throw new IllegalArgumentException("La data della consegna al Ministero non può essere futura.");
        }

        OperatorQuarterlySheet sheet = sheets.findById(sheetId)
                .filter(OperatorQuarterlySheet::isSubmitted)
                .orElseThrow(() -> new IllegalArgumentException("Scheda trimestrale non trovata o non ancora inviata."));
        if (sheet.isAnonymized()) {
            throw new IllegalStateException("Una scheda anonimizzata non può essere registrata come consegnata.");
        }
        Instant submittedAt = submittedOn.atStartOfDay(ROME_ZONE).toInstant();
        sheet.recordMinisterSubmission(identity.currentUser().userId(), submittedAt);
        sheets.save(sheet);
        log.info("AUDIT_MINISTER_SHEET_SUBMISSION sheetId={} quarter={} actorId={} timestamp={}",
                sheet.getId(), sheet.getQuarter().code(), identity.currentUser().userId(), submittedAt);
    }

    /**
     * Rettifica i soli dati anagrafici di una scheda trimestrale già inviata su richiesta
     * dell'interessato (art. 16 GDPR, #175), lasciando inalterati trimestre, stato, firma e conteggi.
     *
     * @param sheetId identificativo della scheda
     * @param command dati anagrafici rettificati
     */
    @Transactional
    public void rectifySubmittedSheet(UUID sheetId, RectifyOperatorSheetCommand command) {
        Objects.requireNonNull(sheetId, "Identificativo scheda obbligatorio");
        Objects.requireNonNull(command, "I dati di rettifica sono obbligatori");
        requireBanco();

        OperatorQuarterlySheet sheet = sheets.findById(sheetId)
                .filter(OperatorQuarterlySheet::isSubmitted)
                .orElseThrow(() -> new IllegalArgumentException("Scheda trimestrale non trovata o non ancora inviata."));
        if (sheet.isAnonymized()) {
            throw new IllegalStateException(
                    "La scheda trimestrale è stata anonimizzata e non può più essere rettificata.");
        }

        UUID actorId = identity.currentUser().userId();
        Instant now = now();
        sheet.rectifyPersonalData(
                command.firstName(),
                command.lastName(),
                command.birthPlace(),
                command.birthDate(),
                command.taxCode(),
                actorId,
                now,
                today());
        sheets.save(sheet);
        log.info("AUDIT_GDPR_SHEET_RECTIFICATION sheetId={} quarter={} actorId={} timestamp={}",
                sheet.getId(), sheet.getQuarter().code(), actorId, now);
    }

    private OperatorQuarterlySheetStatusRowView toStatusRow(
            UUID accountId,
            String username,
            String displayName,
            String typeLabel,
            boolean activeAccount,
            ReportingQuarter quarter,
            OperatorQuarterlySheet sheet) {
        if (sheet == null) {
            return new OperatorQuarterlySheetStatusRowView(
                    accountId, null, username, displayName, typeLabel, activeAccount,
                    displayStatus(null, quarter), null, null, false, null, null);
        }
        SectionOneDisplayStatus displayStatus = displayStatus(sheet.getStatus(), quarter);
        boolean submitted = sheet.isSubmitted();
        return new OperatorQuarterlySheetStatusRowView(
                accountId,
                submitted ? sheet.getId() : null,
                username,
                displayName,
                typeLabel,
                activeAccount,
                displayStatus,
                sheet.getUpdatedAt(),
                sheet.getSubmittedAt(),
                submitted && sheet.isSubmittedLate(submissionGraceDays),
                submitted ? sheet.getHoursWorked() : null,
                submitted ? sheet.getTotalBeneficiariesCount() : null);
    }
    private static String fallbackFullName(OperatorQuarterlySheet sheet) {
        if (sheet.isAnonymized()) {
            return "Account anonimizzato";
        }
        String first = sheet.getFirstName() == null ? "" : sheet.getFirstName();
        String last = sheet.getLastName() == null ? "" : sheet.getLastName();
        String joined = (first + " " + last).trim();
        return joined.isEmpty() ? "Operatore " + sheet.getOperatorAccountId().toString().substring(0, 8) : joined;
    }

    private static OperatorSheetContent emptyContent(OperatorEmploymentType defaultType) {
        return new OperatorSheetContent(
                null,
                null,
                null,
                null,
                null,
                defaultType,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                Map.of(),
                Set.of(),
                null,
                false,
                null);
    }

    private static OperatorEmploymentType defaultEmploymentType(OperatorType operatorType) {
        if (operatorType == null) {
            return OperatorEmploymentType.INTERNO;
        }
        return switch (operatorType) {
            case INTERNO -> OperatorEmploymentType.INTERNO;
            case ESTERNO -> OperatorEmploymentType.ESTERNO_TERRITORIO;
        };
    }

    private static Map<RecipientCategory, Long> zeroCategoryMap() {
        Map<RecipientCategory, Long> map = new EnumMap<>(RecipientCategory.class);
        for (RecipientCategory category : RecipientCategory.values()) {
            map.put(category, 0L);
        }
        return map;
    }

    private SectionOneDisplayStatus displayStatus(SubmissionStatus status, ReportingQuarter quarter) {
        return SectionOneDisplayStatus.of(status, today().isAfter(quarter.submissionDeadline(submissionGraceDays)));
    }

    /**
     * Restituisce il trimestre corrente calcolato sul {@link Clock} configurato nel servizio.
     *
     * @return trimestre corrente
     */
    public ReportingQuarter currentQuarter() {
        return ReportingQuarter.of(today());
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private Instant now() {
        return Instant.now(clock);
    }

    private CurrentUser requirePaidOperator() {
        CurrentUser user = identity.currentUser();
        if (user.role() != UserRole.OPERATORE_PAGATO_DAL_BANCO) {
            log.warn("Accesso scheda trimestrale negato: userId={}, ruolo={}", user.userId(), user.role());
            throw new AccessDeniedException("Operazione consentita solo a un Operatore pagato dal Banco.");
        }
        return user;
    }

    private void requireBanco() {
        CurrentUser user = identity.currentUser();
        if (user.role() != UserRole.OPERATORE_BANCO) {
            log.warn("Accesso consultazione schede operatore Banco negato: userId={}, ruolo={}",
                    user.userId(), user.role());
            throw new AccessDeniedException("Operazione consentita solo all'Operatore del Banco.");
        }
    }
}
