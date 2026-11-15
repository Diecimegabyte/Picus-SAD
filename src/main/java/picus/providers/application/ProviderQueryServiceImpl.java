package picus.providers.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderType;
import picus.providers.api.ProviderView;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderRepository;

/** Implementa il contratto esistente con viste di sola lettura e filtro per misura. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class ProviderQueryServiceImpl implements ProviderQueryService {
    private final ProviderRepository providers;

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

    private static ProviderView view(Provider p) {
        return new ProviderView(p.getId(), p.getDisplayName(), ProviderType.valueOf(p.getKind().name()), p.getMunicipality());
    }
}
