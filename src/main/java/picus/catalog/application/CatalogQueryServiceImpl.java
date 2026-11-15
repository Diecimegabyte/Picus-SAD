package picus.catalog.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.catalog.domain.Measure;
import picus.catalog.domain.MeasureRepository;

/**
 * Implementazione del contratto di consultazione del catalogo misure (US-04).
 */
@Service
@RequiredArgsConstructor
public class CatalogQueryServiceImpl implements CatalogQueryService {

    private final MeasureRepository measureRepository;

    @Override
    @Transactional(readOnly = true)
    public List<MeasureView> activeMeasures() {
        return measureRepository.findAllActive().stream()
            .map(this::toView)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MeasureView> findById(UUID measureId) {
        if (measureId == null) {
            return Optional.empty();
        }
        return measureRepository.findById(measureId).map(this::toView);
    }

    private MeasureView toView(Measure measure) {
        return new MeasureView(measure.getId(), measure.getName(), measure.getDescription());
    }
}
