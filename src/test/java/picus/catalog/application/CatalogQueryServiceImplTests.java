package picus.catalog.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import picus.catalog.api.MeasureView;
import picus.catalog.domain.Measure;
import picus.catalog.domain.MeasureRepository;

@ExtendWith(MockitoExtension.class)
class CatalogQueryServiceImplTests {

    @Mock
    private MeasureRepository measureRepository;

    private CatalogQueryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CatalogQueryServiceImpl(measureRepository);
    }

    @Test
    void activeMeasuresReturnsAllActiveMeasuresMappedToView() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        Measure m1 = new Measure(id1, "Accoglienza e ascolto", "Descrizione 1", true);
        Measure m2 = new Measure(id2, "Sostegno psicologico", "Descrizione 2", true);

        when(measureRepository.findAllActive()).thenReturn(List.of(m1, m2));

        List<MeasureView> views = service.activeMeasures();

        assertThat(views).hasSize(2);
        assertThat(views.get(0)).isEqualTo(new MeasureView(id1, "Accoglienza e ascolto", "Descrizione 1"));
        assertThat(views.get(1)).isEqualTo(new MeasureView(id2, "Sostegno psicologico", "Descrizione 2"));
    }

    @Test
    void activeMeasuresReturnsEmptyListWhenNoActiveMeasures() {
        when(measureRepository.findAllActive()).thenReturn(List.of());

        List<MeasureView> views = service.activeMeasures();

        assertThat(views).isNotNull().isEmpty();
    }

    @Test
    void findByIdReturnsMeasureWhenPresent() {
        UUID id = UUID.randomUUID();
        Measure m = new Measure(id, "Educativa alimentare", "Descrizione 3", true);
        when(measureRepository.findById(id)).thenReturn(Optional.of(m));

        Optional<MeasureView> result = service.findById(id);

        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(new MeasureView(id, "Educativa alimentare", "Descrizione 3"));
    }

    @Test
    void findByIdReturnsEmptyWhenNotPresent() {
        UUID id = UUID.randomUUID();
        when(measureRepository.findById(id)).thenReturn(Optional.empty());

        Optional<MeasureView> result = service.findById(id);

        assertThat(result).isEmpty();
    }
}
