package picus.catalog.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.domain.Measure;
import picus.catalog.domain.MeasureRepository;

@SpringBootTest
@Transactional
class JpaMeasureRepositoryTests {

    @Autowired
    private MeasureRepository measureRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void demoMeasuresAreInitialized() {
        List<Measure> active = measureRepository.findAllActive();
        assertThat(active).hasSize(12);
        assertThat(active).extracting(Measure::getName)
            .contains("Accoglienza e ascolto", "Sostegno psicologico", "Altro da definire");
    }

    @Test
    void savesAndFindsActiveMeasure() {
        Measure measure = new Measure("Nuova Misura", "Descrizione", true);
        Measure saved = measureRepository.save(measure);

        assertThat(saved.getId()).isNotNull();
        Optional<Measure> found = measureRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Nuova Misura");
    }

    @Test
    void namesDifferingOnlyByCaseAreRejectedByTheDatabase() {
        measureRepository.save(new Measure("Alfa", "Desc", true));
        entityManager.flush();

        assertThatThrownBy(() -> {
            measureRepository.save(new Measure("alfa", "Desc", true));
            entityManager.flush();
        }).isInstanceOf(PersistenceException.class);
    }

    @Test
    void maximumLengthNameThatGrowsWhenLowercasedIsSaved() {
        String name = "A".repeat(149) + "İ"; // 150 caratteri, 151 in minuscolo (review #91)
        assertThat(name.toLowerCase(java.util.Locale.ROOT)).hasSize(151);

        Measure saved = measureRepository.save(new Measure(name, "Desc", true));
        entityManager.flush();

        assertThat(measureRepository.findById(saved.getId())).get().extracting(Measure::getName).isEqualTo(name);
    }

    @Test
    void inactiveMeasuresAreNotReturnedByFindAllActive() {
        Measure inactive = new Measure("Misura Disattivata", "Desc", false);
        measureRepository.save(inactive);

        List<Measure> active = measureRepository.findAllActive();
        assertThat(active).extracting(Measure::getName).doesNotContain("Misura Disattivata");
    }
}
