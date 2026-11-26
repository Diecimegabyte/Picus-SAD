package picus.providers.application;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;
import picus.providers.api.OfferedMeasureView;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderType;
import picus.providers.domain.ProviderKind;
import picus.providers.api.ProviderView;
import picus.providers.api.WeeklySlotView;
import picus.providers.domain.OfferedMeasure;
import picus.providers.domain.OfferedMeasureRepository;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderRepository;

/**
 * Consulta i profili erogatori US-09 e le dichiarazioni di capacità US-05. La prossimità usa le adiacenze ISTAT
 * del {@link MunicipalityDirectory}, confrontate per codice ISTAT.
 */
@Service
@Transactional(readOnly = true)
class ProviderQueryServiceImpl implements ProviderQueryService {
    private final ProviderRepository providers;
    private final OfferedMeasureRepository offeredMeasures;
    private final CatalogQueryService catalog;
    private final OrganizationQueryService organizations;
    private final MunicipalityDirectory directory;

    @Autowired
    public ProviderQueryServiceImpl(ProviderRepository providers,
                                    OfferedMeasureRepository offeredMeasures,
                                    CatalogQueryService catalog,
                                    OrganizationQueryService organizations,
                                    MunicipalityDirectory directory) {
        this.providers = providers;
        this.offeredMeasures = offeredMeasures;
        this.catalog = catalog;
        this.organizations = organizations;
        this.directory = directory;
    }

    /**
     * Candidati alla misura: Centro PICUS e Operatori dalla griglia US-09; le OPT erogatrici solo se dichiarano
     * la misura (US-05), così il profilo non va tenuto allineato a mano.
     */
    @Override
    public List<ProviderView> findProvidersOffering(UUID measureId) {
        if (measureId == null) { return List.of(); }
        return offering(measureId, optsById());
    }

    /** Profili e OPT letti in blocco: con centinaia di OPT, una query per OPT renderebbe lenta la pratica. */
    private List<ProviderView> offering(UUID measureId, Map<UUID, OrganizationView> opts) {
        List<Provider> offering = new ArrayList<>(providers.findOffering(measureId).stream()
            .filter(provider -> provider.getKind() != ProviderKind.OPT_EROGATRICE).toList());
        List<UUID> declaring = offeredMeasures.findByMeasureId(measureId).stream()
            .map(OfferedMeasure::getOrganizationId).distinct().toList();
        if (!declaring.isEmpty()) {
            providers.findByOrganizationIdIn(declaring).stream()
                .filter(provider -> provider.getKind() == ProviderKind.OPT_EROGATRICE)
                .forEach(offering::add);
        }
        return offering.stream()
            .sorted(Comparator.comparing(Provider::getDisplayName).thenComparing(Provider::getId))
            .map(provider -> view(provider, opts::get)).toList();
    }

    private Map<UUID, OrganizationView> optsById() {
        return organizations.findAllOpts().stream()
            .collect(Collectors.toMap(OrganizationView::id, Function.identity()));
    }

    /**
     * Esclude l'OPT che ha fatto la richiesta: non può essere candidata per la propria richiesta. Ordina per
     * prossimità: stesso comune, comune confinante, altro comune. Il codice ISTAT di ogni candidato si legge una volta sola.
     */
    @Override
    public List<ProviderView> findProvidersOffering(UUID measureId, UUID requestingOrganizationId) {
        if (measureId == null) { return List.of(); }
        Map<UUID, OrganizationView> opts = optsById();
        List<ProviderView> candidates = offering(measureId, opts).stream()
            .filter(provider -> requestingOrganizationId == null
                || !requestingOrganizationId.equals(provider.organizationId()))
            .toList();
        if (requestingOrganizationId == null) { return candidates; }
        Optional<String> requestingCode = Optional.ofNullable(opts.get(requestingOrganizationId))
            .map(OrganizationView::municipalityCode);
        if (requestingCode.isEmpty()) { return candidates; }

        return candidates.stream()
            .map(provider -> withProximityRank(provider,
                proximityRank(requestingCode.get(), municipalityCode(provider, opts))))
            .sorted(Comparator
                .comparingInt(ProviderView::proximityRank)
                .thenComparing(ProviderView::municipality, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ProviderView::displayName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(provider -> provider.id().toString()))
            .toList();
    }

    /** 0 stesso comune, 1 comune confinante, 2 altro comune o comune sconosciuto. */
    private int proximityRank(String requestingCode, String candidateCode) {
        if (candidateCode == null) { return 2; }
        if (candidateCode.equals(requestingCode)) { return 0; }
        return directory.areAdjacent(requestingCode, candidateCode) ? 1 : 2;
    }

    /**
     * Codice ISTAT del candidato: per un'OPT quello attuale dell'organizzazione, per gli altri quello ricavato dal
     * nome del comune. {@code null} se il comune non è noto.
     */
    private String municipalityCode(ProviderView provider, Map<UUID, OrganizationView> opts) {
        if (provider.organizationId() != null) {
            return Optional.ofNullable(opts.get(provider.organizationId())).map(OrganizationView::municipalityCode)
                .orElse(null);
        }
        return directory.findByName(provider.municipality()).map(Municipality::code).orElse(null);
    }

    @Override
    public Optional<ProviderView> findById(UUID providerId) {
        if (providerId == null) { return Optional.empty(); }
        return providers.findById(providerId)
            .map(provider -> view(provider, id -> organizations.findById(id).orElse(null)));
    }

    @Override
    public List<UUID> findProviderIdsAnsweredBy(UUID userId, UUID organizationId) {
        List<Provider> answering = new ArrayList<>();
        if (organizationId != null) { answering.addAll(providers.findByOrganizationId(organizationId)); }
        if (userId != null) { answering.addAll(providers.findByAccountUserId(userId)); }
        return answering.stream().map(Provider::getId).toList();
    }

    @Override
    public List<OfferedMeasureView> findOfferedMeasuresByOrganization(UUID organizationId) {
        if (organizationId == null) { return List.of(); }
        return offeredMeasures.findByOrganizationId(organizationId).stream()
            .map(this::toOfferedMeasureView)
            .toList();
    }

    private OfferedMeasureView toOfferedMeasureView(OfferedMeasure offered) {
        String measureName = catalog.findById(offered.getMeasureId())
            .map(MeasureView::name)
            .orElse("Misura " + offered.getMeasureId());
        List<WeeklySlotView> slots = offered.getAvailabilitySlots().stream()
            .map(slot -> new WeeklySlotView(slot.getDayOfWeek(), slot.getStartTime(), slot.getEndTime()))
            .toList();
        return new OfferedMeasureView(offered.getId(), offered.getOrganizationId(),
            offered.getMeasureId(), measureName, slots);
    }

    /**
     * Per un'OPT il comune mostrato è quello attuale dell'organizzazione: la copia in {@code Provider} non si
     * aggiorna quando l'OPT cambia comune.
     */
    private ProviderView view(Provider p, Function<UUID, OrganizationView> organizationById) {
        String municipality = p.getMunicipality();
        if (p.getKind() == ProviderKind.OPT_EROGATRICE && p.getOrganizationId() != null) {
            municipality = Optional.ofNullable(organizationById.apply(p.getOrganizationId()))
                .map(OrganizationView::municipality).orElse(municipality);
        }
        return new ProviderView(p.getId(), p.getDisplayName(), providerType(p.getKind()), municipality,
            p.getOrganizationId(), p.getAccountUserId(), 2);
    }

    private static ProviderView withProximityRank(ProviderView v, int rank) {
        return new ProviderView(v.id(), v.displayName(), v.type(), v.municipality(),
            v.organizationId(), v.accountUserId(), rank);
    }

    /** Switch senza default: un nuovo tipo interno non compila finché non ha un tipo pubblico. */
    private static ProviderType providerType(ProviderKind kind) {
        return switch (kind) {
            case OPT_EROGATRICE -> ProviderType.OPT_EROGATRICE;
            case OPERATORE_PAGATO_DAL_BANCO -> ProviderType.OPERATORE_PAGATO_DAL_BANCO;
            case CENTRO_PICUS -> ProviderType.CENTRO_PICUS;
        };
    }
}
