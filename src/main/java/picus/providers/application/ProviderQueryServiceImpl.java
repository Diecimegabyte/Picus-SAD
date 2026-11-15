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
import picus.providers.api.ProviderView;
import picus.providers.api.WeeklySlotView;
import picus.providers.domain.OfferedMeasure;
import picus.providers.domain.OfferedMeasureRepository;

/**
 * Implementazione del contratto di consultazione del modulo {@code providers}.
 */
@Service
@RequiredArgsConstructor
public class ProviderQueryServiceImpl implements ProviderQueryService {

    private final OfferedMeasureRepository offeredMeasureRepository;
    private final CatalogQueryService catalogQueryService;

    @Override
    @Transactional(readOnly = true)
    public List<ProviderView> findProvidersOffering(UUID measureId) {
        if (measureId == null) {
            return List.of();
        }
        return offeredMeasureRepository.findByMeasureId(measureId).stream()
            .map(offered -> new ProviderView(
                offered.getOrganizationId(),
                "OPT Erogatrice",
                ProviderType.OPT_EROGATRICE,
                "Territoriale"
            ))
            .distinct()
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProviderView> findById(UUID providerId) {
        if (providerId == null) {
            return Optional.empty();
        }
        List<OfferedMeasure> measures = offeredMeasureRepository.findByOrganizationId(providerId);
        if (measures.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new ProviderView(
            providerId,
            "OPT Erogatrice",
            ProviderType.OPT_EROGATRICE,
            "Territoriale"
        ));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfferedMeasureView> findOfferedMeasuresByOrganization(UUID organizationId) {
        if (organizationId == null) {
            return List.of();
        }
        return offeredMeasureRepository.findByOrganizationId(organizationId).stream()
            .map(this::toOfferedMeasureView)
            .toList();
    }

    private OfferedMeasureView toOfferedMeasureView(OfferedMeasure offered) {
        String measureName = catalogQueryService.findById(offered.getMeasureId())
            .map(MeasureView::name)
            .orElse("Misura " + offered.getMeasureId());

        Set<WeeklySlotView> slotViews = offered.getAvailabilitySlots().stream()
            .map(slot -> new WeeklySlotView(slot.getDayOfWeek(), slot.getTimeSlot().name()))
            .collect(Collectors.toSet());

        return new OfferedMeasureView(
            offered.getId(),
            offered.getOrganizationId(),
            offered.getMeasureId(),
            measureName,
            slotViews
        );
    }
}
