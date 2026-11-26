package picus.providers.application;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import picus.catalog.api.CatalogQueryService;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.OrganizationQueryService;
import picus.providers.api.ProviderType;
import picus.providers.domain.*;

@ExtendWith(MockitoExtension.class)
class ProviderQueryServiceTests {
    @Mock ProviderRepository repository;
    @Mock OfferedMeasureRepository offeredMeasures;
    @Mock CatalogQueryService catalog;
    ProviderQueryServiceImpl service;
    UUID measure = UUID.randomUUID();
    @BeforeEach void setup() {
        service = new ProviderQueryServiceImpl(repository, offeredMeasures, catalog, mock(OrganizationQueryService.class), mock(MunicipalityDirectory.class));
    }

    @ParameterizedTest @EnumSource(ProviderKind.class)
    void mapsEveryDomainKindWithoutExposingTheEntity(ProviderKind kind) {
        UUID organization = kind == ProviderKind.OPERATORE_OPT ? UUID.randomUUID() : null;
        var provider = new Provider(UUID.randomUUID(), "Demo", kind, "Comune demo", Set.of(measure), organization, null);
        when(repository.findById(provider.getId())).thenReturn(Optional.of(provider));
        var view = service.findById(provider.getId()).orElseThrow();
        assertThat(view.id()).isEqualTo(provider.getId());
        assertThat(view.displayName()).isEqualTo("Demo");
        assertThat(view.municipality()).isEqualTo("Comune demo");
        assertThat(view.type()).isEqualTo(ProviderType.valueOf(kind.name()));
    }

    @Test void measureIsPassedToTheRepositoryAndResultIsReadOnly() {
        var provider = new Provider(UUID.randomUUID(), "Demo", ProviderKind.CENTRO_PICUS, "Comune", Set.of(measure));
        when(repository.findOffering(measure)).thenReturn(List.of(provider));
        var result = service.findProvidersOffering(measure);
        assertThat(result).extracting(p -> p.id()).containsExactly(provider.getId());
        assertThatThrownBy(result::clear).isInstanceOf(UnsupportedOperationException.class);
        verify(repository).findOffering(measure);
    }

    @Test void absentAndNullReferencesReturnEmptyResults() {
        UUID absent = UUID.randomUUID();
        when(repository.findById(absent)).thenReturn(Optional.empty());
        when(repository.findOffering(absent)).thenReturn(List.of());
        assertThat(service.findById(absent)).isEmpty();
        assertThat(service.findProvidersOffering(absent)).isEmpty();
        clearInvocations(repository);
        assertThat(service.findById(null)).isEmpty();
        assertThat(service.findProvidersOffering(null)).isEmpty();
        verifyNoInteractions(repository);
    }
}
