package picus.providers.application;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.OperatorAccountView;
import picus.identity.api.OperatorContactView;
import picus.identity.api.UserRole;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;
import picus.providers.domain.OperatorSheet;
import picus.providers.domain.OperatorSheetCategory;
import picus.providers.domain.OperatorSheetRepository;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;

/**
 * Gestione delle schede operatore (US-06). Solo il Banco vede e modifica le schede.
 */
@Service
@RequiredArgsConstructor
public class OperatorSheetService {

    private final OperatorSheetRepository sheets;
    private final ProviderRepository providers;
    private final IdentityQueryService identity;
    private final OrganizationQueryService organizations;
    private final MunicipalityDirectory directory;
    private final CatalogQueryService catalog;

    /**
     * Elenca tutte le schede, per tipologia e poi per nome.
     *
     * @return le schede viste dal Banco
     */
    @Transactional(readOnly = true)
    public List<OperatorSheetView> listSheets() {
        requireBanco();
        List<OperatorSheet> all = sheets.findAll();
        Map<UUID, Provider> providerById = providers.findAllById(all.stream().map(OperatorSheet::getProviderId).toList())
            .stream().collect(Collectors.toMap(Provider::getId, Function.identity()));
        Map<UUID, Optional<MeasureView>> measures = new HashMap<>();
        return all.stream()
            .map(sheet -> toView(sheet, providerById.get(sheet.getProviderId()),
                id -> measures.computeIfAbsent(id, catalog::findById)))
            .sorted(Comparator.comparing(OperatorSheetView::typologyLabel)
                .thenComparing(OperatorSheetView::fullName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
            .toList();
    }

    /**
     * Cerca una scheda per identificativo.
     *
     * @param id identificativo della scheda
     * @return la scheda, o vuoto
     */
    @Transactional(readOnly = true)
    public Optional<OperatorSheetView> findSheet(UUID id) {
        requireBanco();
        return sheets.findById(id).map(this::toView);
    }

    private OperatorSheetView toView(OperatorSheet sheet) {
        return toView(sheet, findProvider(sheet.getProviderId()), catalog::findById);
    }

    /**
     * Dati per il form di modifica: vista, comune principale, comuni coperti e misure.
     *
     * @param id identificativo della scheda
     * @return i dati, o vuoto se la scheda non esiste
     */
    @Transactional(readOnly = true)
    public Optional<OperatorSheetEditData> findForEdit(UUID id) {
        requireBanco();
        return sheets.findById(id).map(sheet -> {
            Provider provider = findProvider(sheet.getProviderId());
            String code = directory.findByName(provider.getMunicipality()).map(Municipality::code).orElse(null);
            return new OperatorSheetEditData(toView(sheet), code, provider.getCoveredMunicipalityCodes(),
                provider.getOfferedMeasureIds());
        });
    }

    /**
     * Operatori del Banco attivi che non hanno ancora una scheda.
     *
     * @return gli account senza scheda
     */
    @Transactional(readOnly = true)
    public List<OperatorAccountView> operatorsWithoutSheet() {
        requireBanco();
        Set<UUID> withSheet = sheets.findAll().stream().map(OperatorSheet::getAccountUserId)
            .filter(Objects::nonNull).collect(Collectors.toSet());
        return identity.findActiveOperators().stream()
            .filter(operator -> !withSheet.contains(operator.id()))
            .toList();
    }

    /**
     * Crea la scheda di un Operatore pagato dal Banco, riusando il suo candidato se esiste già.
     *
     * @param command dati della scheda
     * @return identificativo della scheda creata
     */
    @Transactional
    public UUID createBancoOperatorSheet(CreateBancoOperatorSheetCommand command) {
        requireBanco();
        UUID accountId = command.accountUserId();
        OperatorContactView contact = identity.findOperatorContact(accountId)
            .filter(OperatorContactView::active)
            .orElseThrow(() -> new IllegalArgumentException("Scegli un operatore del Banco attivo."));
        if (sheets.findByAccountUserId(accountId).isPresent()) {
            throw new IllegalArgumentException("Questo operatore ha già una scheda.");
        }
        Coverage coverage = validateCoverage(command.municipalityCode(), command.coveredMunicipalityCodes(),
            command.measureIds());

        Provider provider = providers.findByAccountUserId(accountId).stream()
            .filter(p -> p.getKind() == ProviderKind.OPERATORE_PAGATO_DAL_BANCO)
            .findFirst()
            .orElseGet(() -> new Provider(UUID.randomUUID(), contact.fullName(),
                ProviderKind.OPERATORE_PAGATO_DAL_BANCO, coverage.mainName(), coverage.measureIds(), null, accountId));
        provider.updateCoverage(contact.fullName(), coverage.mainName(), coverage.coveredCodes(), coverage.measureIds());
        providers.save(provider);

        OperatorSheet sheet = OperatorSheet.forBancoOperator(provider.getId(), accountId, command.qualification(),
            command.inPerson(), command.remote());
        sheets.save(sheet);
        return sheet.getId();
    }

    /**
     * Crea la scheda di un operatore messo a disposizione da un'OPT (sempre in presenza).
     *
     * @param command dati della scheda
     * @return identificativo della scheda creata
     */
    @Transactional
    public UUID createOptOperatorSheet(CreateOptOperatorSheetCommand command) {
        requireBanco();
        boolean knownOpt = organizations.findAllOpts().stream()
            .anyMatch(opt -> opt.id().equals(command.organizationId()));
        if (!knownOpt) {
            throw new IllegalArgumentException("Scegli l'OPT di appartenenza.");
        }
        Coverage coverage = validateCoverage(command.municipalityCode(), command.coveredMunicipalityCodes(),
            command.measureIds());

        // La scheda valida nome e contatti prima di creare il candidato, che ne riprende il nome.
        UUID providerId = UUID.randomUUID();
        OperatorSheet sheet = OperatorSheet.forOptOperator(providerId, command.fullName(), command.phone(),
            command.email(), command.qualification());
        Provider provider = new Provider(providerId, sheet.getFullName(), ProviderKind.OPERATORE_OPT,
            coverage.mainName(), coverage.measureIds(), command.organizationId(), null);
        provider.updateCoverage(sheet.getFullName(), coverage.mainName(), coverage.coveredCodes(), coverage.measureIds());
        providers.save(provider);
        sheets.save(sheet);
        return sheet.getId();
    }

    /**
     * Modifica una scheda. Gli operatori delle OPT restano in presenza; per il Centro PICUS la copertura
     * non si modifica qui, quindi il suo candidato non cambia.
     *
     * @param id identificativo della scheda
     * @param command nuovi dati
     */
    @Transactional
    public void updateSheet(UUID id, UpdateOperatorSheetCommand command) {
        requireBanco();
        OperatorSheet sheet = sheets.findById(id).orElseThrow(OperatorSheetNotFoundException::new);
        OperatorSheetCategory category = sheet.getCategory();
        boolean opt = category == OperatorSheetCategory.OPERATORE_OPT;

        sheet.updateDetails(command.qualification(), opt || command.inPerson(), !opt && command.remote());
        if (!sheet.hasAccount()) {
            sheet.updateContacts(command.fullName(), command.phone(), command.email());
        }
        if (category != OperatorSheetCategory.CENTRO_PICUS) {
            Coverage coverage = validateCoverage(command.municipalityCode(), command.coveredMunicipalityCodes(),
                command.measureIds());
            Provider provider = findProvider(sheet.getProviderId());
            String displayName = opt
                ? sheet.getFullName()
                : identity.findOperatorContact(sheet.getAccountUserId())
                    .map(OperatorContactView::fullName)
                    .orElse(provider.getDisplayName());
            provider.updateCoverage(displayName, coverage.mainName(), coverage.coveredCodes(), coverage.measureIds());
            providers.save(provider);
        }
        sheets.save(sheet);
    }

    private OperatorSheetView toView(OperatorSheet sheet, Provider provider,
                                     Function<UUID, Optional<MeasureView>> measureById) {
        if (provider == null) {
            throw new IllegalStateException("Erogatore non trovato: " + sheet.getProviderId());
        }
        boolean banco = sheet.getCategory() == OperatorSheetCategory.OPERATORE_DEL_BANCO;
        Optional<OperatorContactView> contact = sheet.hasAccount()
            ? identity.findOperatorContact(sheet.getAccountUserId())
            : Optional.empty();

        String fullName = banco
            ? contact.map(OperatorContactView::fullName).orElse("Account non disponibile")
            : sheet.getFullName();
        String phone = banco ? contact.map(OperatorContactView::phone).orElse(null) : sheet.getPhone();
        String email = banco ? contact.map(OperatorContactView::email).orElse(null) : sheet.getEmail();

        String typologyLabel = switch (sheet.getCategory()) {
            case OPERATORE_DEL_BANCO -> contact.map(OperatorContactView::typeLabel).orElse("Interno")
                + " pagato dal Banco";
            case OPERATORE_OPT -> "Esterno messo a disposizione da un'OPT";
            case CENTRO_PICUS -> "Interno pagato dal Banco · Centro PICUS";
        };
        String organizationName = sheet.getCategory() == OperatorSheetCategory.OPERATORE_OPT
            ? organizations.findById(provider.getOrganizationId()).map(OrganizationView::name).orElse(null)
            : null;

        List<String> coveredNames = provider.getCoveredMunicipalityCodes().stream()
            .map(directory::find)
            .flatMap(Optional::stream)
            .map(Municipality::name)
            .sorted()
            .toList();
        List<String> measureNames = provider.getOfferedMeasureIds().stream()
            .map(measureById)
            .flatMap(Optional::stream)
            .map(MeasureView::name)
            .sorted()
            .toList();

        return new OperatorSheetView(
            sheet.getId(),
            sheet.getCategory(),
            fullName,
            typologyLabel,
            organizationName,
            sheet.getQualification(),
            provider.getMunicipality(),
            coveredNames,
            sheet.isInPerson(),
            sheet.isRemote(),
            measureNames,
            phone,
            email,
            !sheet.hasAccount(),
            sheet.getCategory() != OperatorSheetCategory.OPERATORE_OPT,
            sheet.getCategory() != OperatorSheetCategory.CENTRO_PICUS);
    }

    /** Verifica comune principale, comuni coperti e misure; il comune principale esce dai coperti. */
    private Coverage validateCoverage(String mainCode, Set<String> coveredCodes, Set<UUID> measureIds) {
        Municipality main = directory.find(mainCode)
            .orElseThrow(() -> new IllegalArgumentException("Scegli il comune principale."));
        Set<String> covered = new LinkedHashSet<>();
        if (coveredCodes != null) {
            for (String code : coveredCodes) {
                if (directory.find(code).isEmpty()) {
                    throw new IllegalArgumentException("Comune non riconosciuto: " + code);
                }
                covered.add(code);
            }
        }
        covered.remove(main.code());

        if (measureIds == null || measureIds.isEmpty()) {
            throw new IllegalArgumentException("Scegli almeno una misura del catalogo.");
        }
        Set<UUID> activeIds = catalog.activeMeasures().stream().map(MeasureView::id).collect(Collectors.toSet());
        for (UUID measureId : measureIds) {
            if (!activeIds.contains(measureId)) {
                throw new IllegalArgumentException("Misura non attiva a catalogo.");
            }
        }
        return new Coverage(main.name(), Set.copyOf(covered), Set.copyOf(measureIds));
    }

    private Provider findProvider(UUID providerId) {
        return providers.findById(providerId)
            .orElseThrow(() -> new IllegalStateException("Erogatore non trovato: " + providerId));
    }

    private void requireBanco() {
        CurrentUser currentUser = identity.currentUser();
        if (currentUser == null || currentUser.role() != UserRole.OPERATORE_BANCO) {
            throw new AccessDeniedException("Operazione consentita solo al Banco");
        }
    }

    /** Esito della validazione: nome del comune principale e insiemi puliti. */
    private record Coverage(String mainName, Set<String> coveredCodes, Set<UUID> measureIds) {
    }
}
