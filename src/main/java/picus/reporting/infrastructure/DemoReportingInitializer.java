package picus.reporting.infrastructure;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.OperatorAccountView;
import picus.organizations.api.OrganizationQueryService;
import picus.reporting.domain.OperatorContractLevel;
import picus.reporting.domain.OperatorContractType;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReport.MeasureCategoryKey;
import picus.reporting.domain.SectionOneReportRepository;
import picus.reporting.domain.ServiceNetworkNode;

/**
 * Popola all'avvio della demo locale dati fittizi di rendicontazione su tre trimestri precedenti già chiusi
 * rispetto al trimestre corrente (US-15, US-17, US-18, US-21).
 *
 * <p>Solo per la demo locale: controllato dalla proprietà {@code picus.demo.reporting} (spento nei test di default).
 * È idempotente e contiene esclusivamente dati fittizi, senza dati personali di assistiti (QS-03).
 */
@Component
@ConditionalOnProperty(name = "picus.demo.reporting", havingValue = "true", matchIfMissing = false)
@Order(4)
class DemoReportingInitializer implements ApplicationRunner {

    private static final ZoneId ROME_ZONE = ZoneId.of("Europe/Rome");

    static final UUID OPT_ALPHA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OPT_BETA_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    static final UUID OPT_SANTA_LUCIA_ID = UUID.fromString("a0000000-0000-4000-8000-000000000001");
    static final UUID OPT_CASALNUOVO_ID = UUID.fromString("a0000000-0000-4000-8000-000000000003");
    static final UUID OPT_POZZUOLI_ID = UUID.fromString("a0000000-0000-4000-8000-000000000004");

    private static final String OPT_ALPHA_USERNAME = "operatore-opt";
    private static final String OPT_BETA_USERNAME = "operatore-opt-2";
    private static final String OPERATOR_USERNAME = "operatore-pagato-dal-banco";
    private static final String DEMO_OPERATOR_CF = "SPSGLI88E54F839Z";

    private final SectionOneReportRepository sectionOneReports;
    private final OperatorQuarterlySheetRepository operatorSheets;
    private final CatalogQueryService catalog;
    private final OrganizationQueryService organizations;
    private final IdentityQueryService identity;
    private final Clock clock;

    @Autowired
    DemoReportingInitializer(
            SectionOneReportRepository sectionOneReports,
            OperatorQuarterlySheetRepository operatorSheets,
            CatalogQueryService catalog,
            OrganizationQueryService organizations,
            IdentityQueryService identity,
            ObjectProvider<Clock> clockProvider) {
        this(
                sectionOneReports,
                operatorSheets,
                catalog,
                organizations,
                identity,
                clockProvider.getIfAvailable(() -> Clock.system(ROME_ZONE)));
    }

    DemoReportingInitializer(
            SectionOneReportRepository sectionOneReports,
            OperatorQuarterlySheetRepository operatorSheets,
            CatalogQueryService catalog,
            OrganizationQueryService organizations,
            IdentityQueryService identity,
            Clock clock) {
        this.sectionOneReports = Objects.requireNonNull(sectionOneReports, "Repository Sezione 1 obbligatorio");
        this.operatorSheets = Objects.requireNonNull(operatorSheets, "Repository schede operatori obbligatorio");
        this.catalog = Objects.requireNonNull(catalog, "CatalogQueryService obbligatorio");
        this.organizations = Objects.requireNonNull(organizations, "OrganizationQueryService obbligatorio");
        this.identity = Objects.requireNonNull(identity, "IdentityQueryService obbligatorio");
        this.clock = Objects.requireNonNull(clock, "Il clock è obbligatorio");
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        LocalDate today = LocalDate.now(clock.withZone(ROME_ZONE));
        ReportingQuarter current = ReportingQuarter.of(today);
        ReportingQuarter q1 = current.previous();
        ReportingQuarter q2 = q1.previous();
        ReportingQuarter q3 = q2.previous();

        Map<String, UUID> measuresByName = indexActiveMeasuresByName();
        if (!measuresByName.isEmpty()) {
            seedSectionOne(q3, q2, q1, measuresByName);
        }
        seedOperatorSheets(q3, q2, q1, today);
    }

    private Map<String, UUID> indexActiveMeasuresByName() {
        Map<String, UUID> byName = new LinkedHashMap<>();
        for (MeasureView measure : catalog.activeMeasures()) {
            byName.putIfAbsent(measure.name(), measure.id());
        }
        return byName;
    }

    private void seedSectionOne(
            ReportingQuarter q3,
            ReportingQuarter q2,
            ReportingQuarter q1,
            Map<String, UUID> measuresByName) {
        UUID alphaActor = accountIdFor(OPT_ALPHA_USERNAME, OPT_ALPHA_ID);
        UUID betaActor = accountIdFor(OPT_BETA_USERNAME, OPT_BETA_ID);
        UUID santaLuciaActor = fallbackActor(OPT_SANTA_LUCIA_ID);
        UUID casalnuovoActor = fallbackActor(OPT_CASALNUOVO_ID);
        UUID pozzuoliActor = fallbackActor(OPT_POZZUOLI_ID);

        // Trimestre q3 (3 trimestri fa): tutte le OPT selezionate hanno inviato.
        saveSectionOne(OPT_ALPHA_ID, q3, true, alphaActor, timestamp(q3, 3, 10, 0), counts(measuresByName,
                entry("Accoglienza e ascolto", SectionOneCategory.DONNE, 12),
                entry("Accoglienza e ascolto", SectionOneCategory.UOMINI, 9),
                entry("Accoglienza e ascolto", SectionOneCategory.STRANIERI, 5),
                entry("Educativa alimentare", SectionOneCategory.MINORI, 8),
                entry("Educativa alimentare", SectionOneCategory.DONNE, 7),
                entry("Accompagnamento ai servizi", SectionOneCategory.ACCOMPAGNATI_AI_SERVIZI, 10),
                entry("Accompagnamento ai servizi", SectionOneCategory.ANZIANI, 4)));
        saveSectionOne(OPT_BETA_ID, q3, true, betaActor, timestamp(q3, 4, 11, 30), counts(measuresByName,
                entry("Sostegno scolastico", SectionOneCategory.MINORI, 14),
                entry("Sostegno scolastico", SectionOneCategory.STRANIERI, 4),
                entry("Sostegno psicologico", SectionOneCategory.DONNE, 6),
                entry("Sostegno psicologico", SectionOneCategory.UOMINI, 5),
                entry("Accoglienza e ascolto", SectionOneCategory.ANZIANI, 3)));
        saveSectionOne(OPT_SANTA_LUCIA_ID, q3, true, santaLuciaActor, timestamp(q3, 5, 9, 45), counts(measuresByName,
                entry("Accoglienza e ascolto", SectionOneCategory.DONNE, 8),
                entry("Accoglienza e ascolto", SectionOneCategory.ANZIANI, 6),
                entry("Educativa alimentare", SectionOneCategory.MINORI, 5)));
        saveSectionOne(OPT_CASALNUOVO_ID, q3, true, casalnuovoActor, timestamp(q3, 6, 15, 15), counts(measuresByName,
                entry("Accompagnamento ai servizi", SectionOneCategory.ACCOMPAGNATI_AI_SERVIZI, 7),
                entry("Orientamento alla ricerca di lavoro", SectionOneCategory.UOMINI, 6),
                entry("Orientamento alla ricerca di lavoro", SectionOneCategory.DONNE, 4)));

        // Trimestre q2 (2 trimestri fa): tutte le OPT selezionate hanno inviato.
        saveSectionOne(OPT_ALPHA_ID, q2, true, alphaActor, timestamp(q2, 2, 11, 0), counts(measuresByName,
                entry("Accoglienza e ascolto", SectionOneCategory.DONNE, 15),
                entry("Accoglienza e ascolto", SectionOneCategory.UOMINI, 11),
                entry("Accoglienza e ascolto", SectionOneCategory.SENZA_DIMORA, 3),
                entry("Educativa alimentare", SectionOneCategory.MINORI, 10),
                entry("Educativa alimentare", SectionOneCategory.DONNE, 9),
                entry("Accompagnamento ai servizi", SectionOneCategory.ACCOMPAGNATI_AI_SERVIZI, 13)));
        saveSectionOne(OPT_BETA_ID, q2, true, betaActor, timestamp(q2, 5, 14, 20), counts(measuresByName,
                entry("Sostegno scolastico", SectionOneCategory.MINORI, 16),
                entry("Sostegno psicologico", SectionOneCategory.DONNE, 8),
                entry("Sostegno psicologico", SectionOneCategory.PERSONE_CON_DISABILITA, 3),
                entry("Tutela legale", SectionOneCategory.STRANIERI, 5)));
        saveSectionOne(OPT_SANTA_LUCIA_ID, q2, true, santaLuciaActor, timestamp(q2, 6, 10, 15), counts(measuresByName,
                entry("Accoglienza e ascolto", SectionOneCategory.DONNE, 9),
                entry("Accoglienza e ascolto", SectionOneCategory.ANZIANI, 7),
                entry("Educativa alimentare", SectionOneCategory.MINORI, 6)));
        saveSectionOne(OPT_POZZUOLI_ID, q2, true, pozzuoliActor, timestamp(q2, 8, 17, 0), counts(measuresByName,
                entry("Prima assistenza medica", SectionOneCategory.ANZIANI, 5),
                entry("Prima assistenza medica", SectionOneCategory.STRANIERI, 4),
                entry("Accompagnamento ai servizi", SectionOneCategory.ACCOMPAGNATI_AI_SERVIZI, 6)));

        // Trimestre q1 (trimestre chiuso più recente): mix di Inviata, In bozza e Mancante.
        saveSectionOne(OPT_ALPHA_ID, q1, true, alphaActor, timestamp(q1, 3, 9, 30), counts(measuresByName,
                entry("Accoglienza e ascolto", SectionOneCategory.DONNE, 11),
                entry("Accoglienza e ascolto", SectionOneCategory.UOMINI, 8),
                entry("Educativa alimentare", SectionOneCategory.MINORI, 9),
                entry("Accompagnamento ai servizi", SectionOneCategory.ACCOMPAGNATI_AI_SERVIZI, 11)));
        saveSectionOne(OPT_SANTA_LUCIA_ID, q1, true, santaLuciaActor, timestamp(q1, 4, 12, 0), counts(measuresByName,
                entry("Accoglienza e ascolto", SectionOneCategory.DONNE, 7),
                entry("Educativa alimentare", SectionOneCategory.ANZIANI, 5)));
        saveSectionOne(OPT_BETA_ID, q1, false, betaActor, timestamp(q1, 2, 15, 0), counts(measuresByName,
                entry("Sostegno scolastico", SectionOneCategory.MINORI, 12),
                entry("Sostegno psicologico", SectionOneCategory.DONNE, 5)));
    }

    private void saveSectionOne(
            UUID organizationId,
            ReportingQuarter quarter,
            boolean submit,
            UUID actorAccountId,
            Instant timestamp,
            Map<MeasureCategoryKey, Integer> counts) {
        if (counts.isEmpty() || !organizations.exists(organizationId)) {
            return;
        }
        if (sectionOneReports.findByOrganizationIdAndQuarter(organizationId, quarter).isPresent()) {
            return;
        }
        SectionOneReport report = SectionOneReport.draft(organizationId, quarter, counts, actorAccountId, timestamp);
        if (submit) {
            report.submit(counts, actorAccountId, timestamp);
        }
        sectionOneReports.save(report);
    }

    private void seedOperatorSheets(
            ReportingQuarter q3,
            ReportingQuarter q2,
            ReportingQuarter q1,
            LocalDate today) {
        Optional<UUID> operatorIdOpt = identity.findActiveOperators().stream()
                .filter(op -> OPERATOR_USERNAME.equals(op.username()))
                .map(OperatorAccountView::id)
                .findFirst();
        if (operatorIdOpt.isEmpty()) {
            return;
        }
        UUID operatorId = operatorIdOpt.get();

        // q3: inviata nei termini (entro 7 giorni dalla chiusura).
        saveOperatorSheet(operatorId, q3, true, timestamp(q3, 4, 16, 0), today, operatorSheetContent(
                new BigDecimal("110.00"),
                14,
                26,
                6,
                categories(
                        cat(SectionOneCategory.DONNE, 15),
                        cat(SectionOneCategory.UOMINI, 11),
                        cat(SectionOneCategory.MINORI, 7),
                        cat(SectionOneCategory.ANZIANI, 4),
                        cat(SectionOneCategory.STRANIERI, 5),
                        cat(SectionOneCategory.ACCOMPAGNATI_AI_SERVIZI, 12)),
                Set.of(ServiceNetworkNode.SERVIZI_SOCIALI_COMUNALI, ServiceNetworkNode.ASL_SERVIZI_SANITARI),
                "Raccordo territoriale periodico con i servizi sociali comunali e il distretto sanitario (dato demo).",
                true,
                "Giulia Esposito"));

        // q2: inviata oltre la scadenza indicativa di 7 giorni (+9 giorni).
        saveOperatorSheet(operatorId, q2, true, timestamp(q2, 9, 10, 30), today, operatorSheetContent(
                new BigDecimal("124.50"),
                18,
                31,
                8,
                categories(
                        cat(SectionOneCategory.DONNE, 17),
                        cat(SectionOneCategory.UOMINI, 14),
                        cat(SectionOneCategory.MINORI, 9),
                        cat(SectionOneCategory.ANZIANI, 5),
                        cat(SectionOneCategory.PERSONE_CON_DISABILITA, 3),
                        cat(SectionOneCategory.STRANIERI, 6),
                        cat(SectionOneCategory.SENZA_DIMORA, 2),
                        cat(SectionOneCategory.ACCOMPAGNATI_AI_SERVIZI, 15)),
                Set.of(
                        ServiceNetworkNode.SERVIZI_SOCIALI_COMUNALI,
                        ServiceNetworkNode.ETS_TERZO_SETTORE,
                        ServiceNetworkNode.SCUOLE_ISTRUZIONE),
                "Attivazione di raccordi con servizi sociali, istituti scolastici ed enti del Terzo Settore (dato demo).",
                true,
                "Giulia Esposito"));

        // q1: salvata in bozza così il trimestre chiuso più recente risulta ancora da sollecitare.
        saveOperatorSheet(operatorId, q1, false, timestamp(q1, 2, 14, 0), today, operatorSheetContent(
                new BigDecimal("96.00"),
                11,
                19,
                4,
                categories(
                        cat(SectionOneCategory.DONNE, 10),
                        cat(SectionOneCategory.UOMINI, 9),
                        cat(SectionOneCategory.MINORI, 5),
                        cat(SectionOneCategory.ACCOMPAGNATI_AI_SERVIZI, 8)),
                Set.of(ServiceNetworkNode.SERVIZI_SOCIALI_COMUNALI),
                "Bozza trimestrale in compilazione per il raccordo con i servizi sociali (dato demo).",
                false,
                null));
    }

    private void saveOperatorSheet(
            UUID operatorAccountId,
            ReportingQuarter quarter,
            boolean submit,
            Instant timestamp,
            LocalDate today,
            OperatorSheetContent content) {
        if (operatorSheets.findByOperatorAccountIdAndQuarter(operatorAccountId, quarter).isPresent()) {
            return;
        }
        OperatorQuarterlySheet sheet = OperatorQuarterlySheet.draft(
                operatorAccountId, quarter, content, operatorAccountId, timestamp, today);
        if (submit) {
            sheet.submit(content, operatorAccountId, timestamp, today);
        }
        operatorSheets.save(sheet);
    }

    private static OperatorSheetContent operatorSheetContent(
            BigDecimal hoursWorked,
            int assistedHouseholds,
            int totalBeneficiaries,
            int directAccesses,
            Map<SectionOneCategory, Integer> categoryCounts,
            Set<ServiceNetworkNode> networkNodes,
            String notes,
            boolean signatureAccepted,
            String signatureName) {
        return new OperatorSheetContent(
                "Giulia",
                "Esposito",
                "Napoli",
                LocalDate.of(1988, 5, 14),
                DEMO_OPERATOR_CF,
                OperatorEmploymentType.INTERNO,
                OperatorContractType.CO_CO_CO,
                OperatorContractLevel.D1,
                new BigDecimal("24.50"),
                hoursWorked,
                assistedHouseholds,
                totalBeneficiaries,
                directAccesses,
                categoryCounts,
                networkNodes,
                notes,
                signatureAccepted,
                signatureName);
    }

    private Instant timestamp(ReportingQuarter quarter, int daysAfterEnd, int hour, int minute) {
        Instant candidate = quarter.endDate()
                .plusDays(daysAfterEnd)
                .atTime(hour, minute)
                .atZone(ROME_ZONE)
                .toInstant();
        Instant now = clock.instant();
        return candidate.isAfter(now) ? now : candidate;
    }

    private UUID accountIdFor(String username, UUID fallbackSeedOrgId) {
        SecurityContext previous = SecurityContextHolder.getContext();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(username, null, List.of()));
        SecurityContextHolder.setContext(context);
        try {
            CurrentUser user = identity.currentUser();
            return user.userId();
        } catch (RuntimeException ex) {
            return fallbackActor(fallbackSeedOrgId);
        } finally {
            SecurityContextHolder.setContext(previous);
        }
    }

    private static UUID fallbackActor(UUID organizationId) {
        return UUID.nameUUIDFromBytes(("picus-demo-reporting-actor-" + organizationId).getBytes(StandardCharsets.UTF_8));
    }

    @SafeVarargs
    private static Map<MeasureCategoryKey, Integer> counts(
            Map<String, UUID> measuresByName,
            MeasureSeed... entries) {
        Map<MeasureCategoryKey, Integer> result = new LinkedHashMap<>();
        for (MeasureSeed item : entries) {
            UUID measureId = measuresByName.get(item.measureName());
            if (measureId != null) {
                result.put(new MeasureCategoryKey(measureId, item.category()), item.count());
            }
        }
        return result;
    }

    private static MeasureSeed entry(String measureName, SectionOneCategory category, int count) {
        return new MeasureSeed(measureName, category, count);
    }

    private static Map<SectionOneCategory, Integer> categories(CategorySeed... entries) {
        Map<SectionOneCategory, Integer> result = new EnumMap<>(SectionOneCategory.class);
        for (CategorySeed item : entries) {
            result.put(item.category(), item.count());
        }
        return result;
    }

    private static CategorySeed cat(SectionOneCategory category, int count) {
        return new CategorySeed(category, count);
    }

    private record MeasureSeed(String measureName, SectionOneCategory category, int count) {
    }

    private record CategorySeed(SectionOneCategory category, int count) {
    }
}
