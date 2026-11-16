package picus.providers.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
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
@RequiredArgsConstructor
@Transactional(readOnly = true)
class ProviderQueryServiceImpl implements ProviderQueryService {
    private final ProviderRepository providers;
    private final OfferedMeasureRepository offeredMeasures;
    private final CatalogQueryService catalog;

    @Override
    public List<ProviderView> findProvidersOffering(UUID measureId) {
        if (measureId == null) { return List.of(); }
        return providers.findOffering(measureId).stream().map(ProviderQueryServiceImpl::view).toList();
    }

    @Override
    public Optional<ProviderView> findById(UUID providerId) {
        if (providerId == null) { return Optional.empty(); }
        return providers.findById(providerId).map(ProviderQueryServiceImpl::view);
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
        Set<WeeklySlotView> slots = offered.getAvailabilitySlots().stream()
            .map(slot -> new WeeklySlotView(slot.getDayOfWeek(), slot.getTimeSlot().name()))
            .collect(Collectors.toSet());
        return new OfferedMeasureView(offered.getId(), offered.getOrganizationId(),
            offered.getMeasureId(), measureName, slots);
    }

    private static ProviderView view(Provider p) {
        return new ProviderView(p.getId(), p.getDisplayName(), providerType(p.getKind()), p.getMunicipality());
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
