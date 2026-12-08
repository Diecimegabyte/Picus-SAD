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
import org.springframework.context.annotation.Profile;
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
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.ReportingQuarter;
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
@Profile("demo")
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
                entry("Accoglienza e ascolto", RecipientCategory.DONNE, 12),
                entry("Accoglienza e ascolto", RecipientCategory.UOMINI, 9),
                entry("Accoglienza e ascolto", RecipientCategory.CITTADINI_PAESI_TERZI, 3),
                entry("Accoglienza e ascolto", RecipientCategory.STRANIERI_E_MINORANZE, 5),
                entry("Educativa alimentare", RecipientCategory.ETA_UNDER_18, 8),
                entry("Educativa alimentare", RecipientCategory.ETA_18_29, 4),
                entry("Educativa alimentare", RecipientCategory.DONNE, 7),
                entry("Educativa alimentare", RecipientCategory.UOMINI, 5),
                entry("Accompagnamento ai servizi", RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 10),
                entry("Accompagnamento ai servizi", RecipientCategory.NUCLEI_SERVIZI_PRIVATI, 3),
                entry("Accompagnamento ai servizi", RecipientCategory.ETA_OVER_65, 4)));
        saveSectionOne(OPT_BETA_ID, q3, true, betaActor, timestamp(q3, 4, 11, 30), counts(measuresByName,
                entry("Sostegno scolastico", RecipientCategory.ETA_UNDER_18, 14),
                entry("Sostegno scolastico", RecipientCategory.STRANIERI_E_MINORANZE, 4),
                entry("Sostegno psicologico", RecipientCategory.DONNE, 6),
                entry("Sostegno psicologico", RecipientCategory.UOMINI, 5),
                entry("Sostegno psicologico", RecipientCategory.ETA_18_29, 4),
                entry("Sostegno psicologico", RecipientCategory.ETA_30_64, 7),
                entry("Accoglienza e ascolto", RecipientCategory.ETA_OVER_65, 3)));
        saveSectionOne(OPT_SANTA_LUCIA_ID, q3, true, santaLuciaActor, timestamp(q3, 5, 9, 45), counts(measuresByName,
                entry("Accoglienza e ascolto", RecipientCategory.DONNE, 8),
                entry("Accoglienza e ascolto", RecipientCategory.ETA_30_64, 2),
                entry("Accoglienza e ascolto", RecipientCategory.ETA_OVER_65, 6),
                entry("Educativa alimentare", RecipientCategory.ETA_UNDER_18, 5)));
        saveSectionOne(OPT_CASALNUOVO_ID, q3, true, casalnuovoActor, timestamp(q3, 6, 15, 15), counts(measuresByName,
                entry("Accompagnamento ai servizi", RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 7),
                entry("Orientamento alla ricerca di lavoro", RecipientCategory.UOMINI, 6),
                entry("Orientamento alla ricerca di lavoro", RecipientCategory.ETA_18_29, 5),
                entry("Orientamento alla ricerca di lavoro", RecipientCategory.ETA_30_64, 5),
                entry("Orientamento alla ricerca di lavoro", RecipientCategory.DONNE, 4)));

        // Trimestre q2 (2 trimestri fa): tutte le OPT selezionate hanno inviato.
        saveSectionOne(OPT_ALPHA_ID, q2, true, alphaActor, timestamp(q2, 2, 11, 0), counts(measuresByName,
                entry("Accoglienza e ascolto", RecipientCategory.DONNE, 15),
                entry("Accoglienza e ascolto", RecipientCategory.UOMINI, 11),
                entry("Accoglienza e ascolto", RecipientCategory.SENZA_DIMORA, 3),
                entry("Educativa alimentare", RecipientCategory.ETA_UNDER_18, 10),
                entry("Educativa alimentare", RecipientCategory.ETA_30_64, 8),
                entry("Educativa alimentare", RecipientCategory.DONNE, 9),
                entry("Educativa alimentare", RecipientCategory.UOMINI, 9),
                entry("Accompagnamento ai servizi", RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 13)));
        saveSectionOne(OPT_BETA_ID, q2, true, betaActor, timestamp(q2, 5, 14, 20), counts(measuresByName,
                entry("Sostegno scolastico", RecipientCategory.ETA_UNDER_18, 16),
                entry("Sostegno psicologico", RecipientCategory.DONNE, 8),
                entry("Sostegno psicologico", RecipientCategory.PERSONE_CON_DISABILITA, 3),
                entry("Tutela legale", RecipientCategory.CITTADINI_PAESI_TERZI, 2),
                entry("Tutela legale", RecipientCategory.STRANIERI_E_MINORANZE, 5)));
        saveSectionOne(OPT_SANTA_LUCIA_ID, q2, true, santaLuciaActor, timestamp(q2, 6, 10, 15), counts(measuresByName,
                entry("Accoglienza e ascolto", RecipientCategory.DONNE, 9),
                entry("Accoglienza e ascolto", RecipientCategory.ETA_30_64, 2),
                entry("Accoglienza e ascolto", RecipientCategory.ETA_OVER_65, 7),
                entry("Educativa alimentare", RecipientCategory.ETA_UNDER_18, 6)));
        saveSectionOne(OPT_POZZUOLI_ID, q2, true, pozzuoliActor, timestamp(q2, 8, 17, 0), counts(measuresByName,
                entry("Prima assistenza medica", RecipientCategory.ETA_OVER_65, 5),
                entry("Prima assistenza medica", RecipientCategory.STRANIERI_E_MINORANZE, 4),
                entry("Accompagnamento ai servizi", RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 6),
                entry("Accompagnamento ai servizi", RecipientCategory.NUCLEI_SERVIZI_PRIVATI, 2)));

        // Trimestre q1 (trimestre chiuso più recente): mix di Inviata, In bozza e Mancante.
        saveSectionOne(OPT_ALPHA_ID, q1, true, alphaActor, timestamp(q1, 3, 9, 30), counts(measuresByName,
                entry("Accoglienza e ascolto", RecipientCategory.DONNE, 11),
                entry("Accoglienza e ascolto", RecipientCategory.UOMINI, 8),
                entry("Educativa alimentare", RecipientCategory.ETA_UNDER_18, 9),
                entry("Accompagnamento ai servizi", RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 11)));
        saveSectionOne(OPT_SANTA_LUCIA_ID, q1, true, santaLuciaActor, timestamp(q1, 4, 12, 0), counts(measuresByName,
                entry("Accoglienza e ascolto", RecipientCategory.DONNE, 7),
                entry("Educativa alimentare", RecipientCategory.ETA_OVER_65, 5)));
        saveSectionOne(OPT_BETA_ID, q1, false, betaActor, timestamp(q1, 2, 15, 0), counts(measuresByName,
                entry("Sostegno scolastico", RecipientCategory.ETA_UNDER_18, 12),
                entry("Sostegno psicologico", RecipientCategory.DONNE, 5)));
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
                        cat(RecipientCategory.DONNE, 15),
                        cat(RecipientCategory.UOMINI, 11),
                        cat(RecipientCategory.ETA_UNDER_18, 7),
                        cat(RecipientCategory.ETA_18_29, 6),
                        cat(RecipientCategory.ETA_30_64, 9),
                        cat(RecipientCategory.ETA_OVER_65, 4),
                        cat(RecipientCategory.CITTADINI_PAESI_TERZI, 3),
                        cat(RecipientCategory.STRANIERI_E_MINORANZE, 5),
                        cat(RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 8),
                        cat(RecipientCategory.NUCLEI_SERVIZI_PRIVATI, 4)),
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
                        cat(RecipientCategory.DONNE, 17),
                        cat(RecipientCategory.UOMINI, 14),
                        cat(RecipientCategory.ETA_UNDER_18, 9),
                        cat(RecipientCategory.ETA_18_29, 7),
                        cat(RecipientCategory.ETA_30_64, 10),
                        cat(RecipientCategory.ETA_OVER_65, 5),
                        cat(RecipientCategory.PERSONE_CON_DISABILITA, 3),
                        cat(RecipientCategory.CITTADINI_PAESI_TERZI, 4),
                        cat(RecipientCategory.STRANIERI_E_MINORANZE, 6),
                        cat(RecipientCategory.SENZA_DIMORA, 2),
                        cat(RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 10),
                        cat(RecipientCategory.NUCLEI_SERVIZI_PRIVATI, 5)),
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
                        cat(RecipientCategory.DONNE, 10),
                        cat(RecipientCategory.UOMINI, 9),
                        cat(RecipientCategory.ETA_UNDER_18, 5),
                        cat(RecipientCategory.ETA_18_29, 4),
                        cat(RecipientCategory.ETA_30_64, 8),
                        cat(RecipientCategory.ETA_OVER_65, 2),
                        cat(RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 6)),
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
            Map<RecipientCategory, Integer> categoryCounts,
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

    private static MeasureSeed entry(String measureName, RecipientCategory category, int count) {
        return new MeasureSeed(measureName, category, count);
    }

    private static Map<RecipientCategory, Integer> categories(CategorySeed... entries) {
        Map<RecipientCategory, Integer> result = new EnumMap<>(RecipientCategory.class);
        for (CategorySeed item : entries) {
            result.put(item.category(), item.count());
        }
        return result;
    }

    private static CategorySeed cat(RecipientCategory category, int count) {
        return new CategorySeed(category, count);
    }

    private record MeasureSeed(String measureName, RecipientCategory category, int count) {
    }

    private record CategorySeed(RecipientCategory category, int count) {
    }
}