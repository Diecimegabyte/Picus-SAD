package picus.reporting.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;
import picus.reporting.api.SectionOneAggregateView;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.SectionOneEntry;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReportRepository;
import picus.requests.api.OrganizationRequestCountView;
import picus.requests.api.RequestStatisticsQueryService;

/**
 * Consolidamento trimestrale per il portale del Banco (US-17, ADR-011): unisce le schede operatori inviate,
 * la Sezione 1 inviata per OPT e le statistiche delle richieste per OPT in viste immutabili.
 */
@Slf4j
@Service
public class QuarterlySummaryService {

    /** Nome mostrato per un'OPT con dati ma assente dall'anagrafica. */
    static final String OPT_NOT_FOUND = "OPT non trovata";

    /** Fuso degli intervalli del trimestre (ReportingQuarter): anche il trimestre predefinito va scelto qui. */
    private static final ZoneId ROME_ZONE = ZoneId.of("Europe/Rome");

    private final OperatorQuarterlySheetRepository sheets;
    private final SectionOneReportRepository sectionOneReports;
    private final SectionOneService sectionOneService;
    private final RequestStatisticsQueryService requestStatistics;
    private final OrganizationQueryService organizations;
    private final IdentityQueryService identity;
    private final OperatorBirthDataResolver birthData;
    private final Clock clock;

    public QuarterlySummaryService(
            OperatorQuarterlySheetRepository sheets,
            SectionOneReportRepository sectionOneReports,
            SectionOneService sectionOneService,
            RequestStatisticsQueryService requestStatistics,
            OrganizationQueryService organizations,
            IdentityQueryService identity,
            OperatorBirthDataResolver birthData,
            Clock clock) {
        this.sheets = Objects.requireNonNull(sheets, "Repository obbligatorio");
        this.sectionOneReports = Objects.requireNonNull(sectionOneReports, "Repository obbligatorio");
        this.sectionOneService = Objects.requireNonNull(sectionOneService, "SectionOneService obbligatorio");
        this.requestStatistics = Objects.requireNonNull(requestStatistics, "RequestStatisticsQueryService obbligatorio");
        this.organizations = Objects.requireNonNull(organizations, "OrganizationQueryService obbligatorio");
        this.identity = Objects.requireNonNull(identity, "IdentityQueryService obbligatorio");
        this.birthData = Objects.requireNonNull(birthData, "OperatorBirthDataResolver obbligatorio");
        this.clock = Objects.requireNonNull(clock, "Il clock è obbligatorio");
    }

    /**
     * Consolida per il Banco le schede operatori, la Sezione 1 e le richieste per OPT del trimestre indicato.
     * Include solo le consegne in stato inviato.
     *
     * @param quarter trimestre da consolidare
     * @return riepilogo trimestrale
     */
    @Transactional(readOnly = true)
    public QuarterlySummaryView summaryFor(ReportingQuarter quarter) {
        Objects.requireNonNull(quarter, "Il trimestre è obbligatorio");
        requireBanco();

        List<OperatorSummaryRowView> operators = sheets.findByQuarter(quarter).stream()
                .filter(OperatorQuarterlySheet::isSubmitted)
                .sorted(Comparator.comparing(OperatorQuarterlySheet::getLastName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(OperatorQuarterlySheet::getFirstName, String.CASE_INSENSITIVE_ORDER))
                .map(this::toOperatorRow)
                .toList();
        OperatorSummaryTotalsView operatorTotals = new OperatorSummaryTotalsView(
                operators.size(),
                operators.stream().map(OperatorSummaryRowView::hoursWorked)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add),
                operators.stream().map(OperatorSummaryRowView::estimatedCost)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add),
                operators.stream().mapToInt(OperatorSummaryRowView::assistedHouseholds).sum(),
                operators.stream().mapToInt(OperatorSummaryRowView::totalBeneficiaries).sum(),
                operators.stream().mapToInt(OperatorSummaryRowView::directAccesses).sum(),
                operatorCategoryTotals(operators));

        // Una sola lettura delle consegne: tabella OPT e dettaglio per misura devono descrivere lo stesso insieme.
        List<SectionOneReport> quarterReports = sectionOneReports.findByQuarter(quarter);
        Map<UUID, SectionOneReport> submittedReports = quarterReports.stream()
                .filter(SectionOneReport::isSubmitted)
                .collect(Collectors.toMap(SectionOneReport::getOrganizationId, r -> r, (a, b) -> a));
        Map<UUID, OrganizationRequestCountView> requestCounts = requestStatistics
                .countByOrganization(quarter.startInstant(), quarter.endInstant()).stream()
                .collect(Collectors.toMap(OrganizationRequestCountView::organizationId, c -> c, (a, b) -> a));
        Map<UUID, String> optNames = organizations.findAllOpts().stream()
                .collect(Collectors.toMap(OrganizationView::id, OrganizationView::name, (a, b) -> a));

        Set<UUID> optIds = new HashSet<>(submittedReports.keySet());
        optIds.addAll(requestCounts.keySet());
        List<OptSummaryRowView> opts = optIds.stream()
                .map(optId -> toOptRow(submittedReports.get(optId), requestCounts.get(optId),
                        optNames.getOrDefault(optId, OPT_NOT_FOUND)))
                .sorted(Comparator.comparing(OptSummaryRowView::optName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        SectionOneAggregateView sectionOne = sectionOneService.aggregateOf(quarter, quarterReports);

        return new QuarterlySummaryView(
                quarter.code(),
                quarter.label(),
                operators,
                operatorTotals,
                opts,
                optCategoryTotals(opts),
                opts.stream().mapToLong(OptSummaryRowView::assistedTotal).sum(),
                requestCounts.values().stream().mapToLong(OrganizationRequestCountView::created).sum(),
                requestCounts.values().stream().mapToLong(OrganizationRequestCountView::accepted).sum(),
                sectionOne);
    }

    /**
     * Restituisce il trimestre corrente: istante dal {@link Clock} configurato, data in {@code Europe/Rome}.
     *
     * @return trimestre corrente
     */
    public ReportingQuarter currentQuarter() {
        return ReportingQuarter.of(LocalDate.ofInstant(clock.instant(), ROME_ZONE));
    }

    private OperatorSummaryRowView toOperatorRow(OperatorQuarterlySheet sheet) {
        Map<String, Integer> countsByCategory = new LinkedHashMap<>();
        for (RecipientCategory category : RecipientCategory.values()) {
            countsByCategory.put(category.name(), sheet.countFor(category));
        }
        OperatorBirthData birth = birthData.of(sheet.getTaxCode());
        return new OperatorSummaryRowView(
                sheet.getLastName(),
                sheet.getFirstName(),
                sheet.getTaxCode(),
                birth.birthDate(),
                birth.birthPlace(),
                sheet.getOperatorType().getLabel(),
                sheet.getContractType() == null ? null : sheet.getContractType().getLabel(),
                sheet.getContractLevel() == null ? null : sheet.getContractLevel().getLabel(),
                sheet.getHourlyGrossCost(),
                sheet.getHoursWorked(),
                sheet.estimatedTotalGrossCost(),
                orZero(sheet.getAssistedHouseholdsCount()),
                orZero(sheet.getTotalBeneficiariesCount()),
                orZero(sheet.getDirectAccessCount()),
                Collections.unmodifiableMap(countsByCategory));
    }

    private static Map<String, Long> operatorCategoryTotals(List<OperatorSummaryRowView> operators) {
        Map<String, Long> totals = new LinkedHashMap<>();
        for (RecipientCategory category : RecipientCategory.values()) {
            totals.put(category.name(), operators.stream()
                    .mapToLong(row -> row.countsByCategory().getOrDefault(category.name(), 0))
                    .sum());
        }
        return Collections.unmodifiableMap(totals);
    }

    private static OptSummaryRowView toOptRow(
            SectionOneReport report,
            OrganizationRequestCountView requests,
            String optName) {
        Map<String, Long> assistedByCategory = new LinkedHashMap<>();
        for (RecipientCategory category : RecipientCategory.values()) {
            assistedByCategory.put(category.name(), 0L);
        }
        if (report != null) {
            for (SectionOneEntry entry : report.getEntries()) {
                assistedByCategory.merge(entry.getCategory().name(), (long) entry.getPeopleCount(), Long::sum);
            }
        }
        // Genere ed Età ripartiscono i destinatari per misura, Condizione si sovrappone e Nuclei conta nuclei familiari.
        long assistedPerMeasure = assistedByCategory.get(RecipientCategory.DONNE.name())
                + assistedByCategory.get(RecipientCategory.UOMINI.name());
        return new OptSummaryRowView(
                optName,
                report != null,
                Collections.unmodifiableMap(assistedByCategory),
                assistedPerMeasure,
                requests == null ? 0L : requests.created(),
                requests == null ? 0L : requests.accepted());
    }

    private static Map<String, Long> optCategoryTotals(List<OptSummaryRowView> opts) {
        Map<String, Long> totals = new LinkedHashMap<>();
        for (RecipientCategory category : RecipientCategory.values()) {
            totals.put(category.name(), opts.stream()
                    .mapToLong(row -> row.assistedByCategory().getOrDefault(category.name(), 0L))
                    .sum());
        }
        return Collections.unmodifiableMap(totals);
    }

    private static int orZero(Integer value) {
        return value == null ? 0 : value;
    }

    private void requireBanco() {
        CurrentUser user = identity.currentUser();
        if (user.role() != UserRole.OPERATORE_BANCO) {
            log.warn("Accesso riepilogo trimestrale negato: userId={}, ruolo={}", user.userId(), user.role());
            throw new AccessDeniedException("Operazione consentita solo all'Operatore del Banco.");
        }
    }
}
