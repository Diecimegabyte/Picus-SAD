package picus.providers.application;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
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

/** Consulta i profili erogatori US-09 e le dichiarazioni di capacità US-05. */
@Service
@Transactional(readOnly = true)
class ProviderQueryServiceImpl implements ProviderQueryService {
    private final ProviderRepository providers;
    private final OfferedMeasureRepository offeredMeasures;
    private final CatalogQueryService catalog;
    private final OrganizationQueryService organizations;
    private final Set<Set<String>> adjacentMunicipalities;

    @Autowired
    public ProviderQueryServiceImpl(ProviderRepository providers,
                                    OfferedMeasureRepository offeredMeasures,
                                    CatalogQueryService catalog,
                                    OrganizationQueryService organizations,
                                    @Value("${picus.municipality-adjacencies:}") String[] adjacencies) {
        this.providers = providers;
        this.offeredMeasures = offeredMeasures;
        this.catalog = catalog;
        this.organizations = organizations;
        this.adjacentMunicipalities = parseAdjacencies(adjacencies);
    }

    /**
     * Candidati alla misura: Centro PICUS e Operatori dalla griglia US-09; le OPT erogatrici solo se dichiarano
     * la misura (US-05), così il profilo non va tenuto allineato a mano.
     */
    @Override
    public List<ProviderView> findProvidersOffering(UUID measureId) {
        if (measureId == null) { return List.of(); }
        List<Provider> offering = new ArrayList<>(providers.findOffering(measureId).stream()
            .filter(provider -> provider.getKind() != ProviderKind.OPT_EROGATRICE).toList());
        offeredMeasures.findByMeasureId(measureId).stream()
            .map(OfferedMeasure::getOrganizationId).distinct()
            .forEach(organizationId -> providers.findByOrganizationId(organizationId).stream()
                .filter(provider -> provider.getKind() == ProviderKind.OPT_EROGATRICE)
                .forEach(offering::add));
        return offering.stream()
            .sorted(Comparator.comparing(Provider::getDisplayName).thenComparing(Provider::getId))
            .map(ProviderQueryServiceImpl::view).toList();
    }

    /** Esclude l'OPT che ha fatto la richiesta: non può essere candidata per la propria richiesta. */
    @Override
    public List<ProviderView> findProvidersOffering(UUID measureId, UUID requestingOrganizationId) {
        if (measureId == null) { return List.of(); }
        List<ProviderView> candidates = findProvidersOffering(measureId).stream()
            .filter(provider -> requestingOrganizationId == null
                || !requestingOrganizationId.equals(provider.organizationId()))
            .toList();
        if (requestingOrganizationId == null) { return candidates; }
        Optional<String> requestingMunicipality = organizations.findById(requestingOrganizationId)
            .map(OrganizationView::municipality);
        if (requestingMunicipality.isEmpty()) { return candidates; }

        String municipality = normalize(requestingMunicipality.get());
        return candidates.stream()
            .map(provider -> withProximityRank(provider, proximityRank(municipality, provider.municipality())))
            .sorted(Comparator
                .comparingInt(ProviderView::proximityRank)
                .thenComparing(ProviderView::municipality, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ProviderView::displayName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(provider -> provider.id().toString()))
            .toList();
    }

    private int proximityRank(String requestingMunicipality, String candidateMunicipality) {
        String candidate = normalize(candidateMunicipality);
        if (candidate.equals(requestingMunicipality)) { return 0; }
        Set<String> pair = new HashSet<>();
        pair.add(requestingMunicipality);
        pair.add(candidate);
        if (adjacentMunicipalities.contains(pair)) { return 1; }
        return 2;
    }

    private static Set<Set<String>> parseAdjacencies(String[] adjacencies) {
        Set<Set<String>> result = new HashSet<>();
        if (adjacencies == null) { return result; }
        Arrays.stream(adjacencies).filter(value -> value != null && value.contains("="))
            .forEach(value -> {
                String[] pair = value.split("=", -1);
                if (pair.length == 2 && !pair[0].isBlank() && !pair[1].isBlank()) {
                    result.add(Set.of(normalize(pair[0]), normalize(pair[1])));
                }
            });
        return result;
    }

    private static String normalize(String municipality) {
        return municipality == null ? "" : municipality.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public Optional<ProviderView> findById(UUID providerId) {
        if (providerId == null) { return Optional.empty(); }
        return providers.findById(providerId).map(ProviderQueryServiceImpl::view);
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

    private static ProviderView view(Provider p) {
        return new ProviderView(p.getId(), p.getDisplayName(), providerType(p.getKind()), p.getMunicipality(),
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
