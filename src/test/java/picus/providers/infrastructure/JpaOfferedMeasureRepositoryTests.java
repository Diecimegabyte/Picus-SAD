package picus.providers.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import picus.providers.domain.OfferedMeasure;
import picus.providers.domain.OfferedMeasureRepository;
import picus.providers.domain.WeeklySlot;

@SpringBootTest
@Transactional
class JpaOfferedMeasureRepositoryTests {

    private static final UUID ORG_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID ORG_BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID MEASURE_1 = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID MEASURE_2 = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private static final WeeklySlot SLOT_MON_AM = new WeeklySlot(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(13, 0));
    private static final WeeklySlot SLOT_TUE_PM = new WeeklySlot(DayOfWeek.TUESDAY, LocalTime.of(14, 0), LocalTime.of(18, 0));

    @Autowired
    private OfferedMeasureRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void savesAndReloadsOfferedMeasureWithSlots() {
        OfferedMeasure measure = new OfferedMeasure(ORG_ALPHA, MEASURE_1, List.of(SLOT_MON_AM, SLOT_TUE_PM));
        OfferedMeasure saved = repository.save(measure);

        entityManager.flush();
        entityManager.clear();

        Optional<OfferedMeasure> reloaded = repository.findById(saved.getId());
        assertThat(reloaded).isPresent();
        assertThat(reloaded.get().getOrganizationId()).isEqualTo(ORG_ALPHA);
        assertThat(reloaded.get().getMeasureId()).isEqualTo(MEASURE_1);
        assertThat(reloaded.get().getAvailabilitySlots()).containsExactlyInAnyOrder(SLOT_MON_AM, SLOT_TUE_PM);
    }

    @Test
    void organizationIsolationWithFindByOrganizationId() {
        repository.save(new OfferedMeasure(ORG_ALPHA, MEASURE_1, List.of(SLOT_MON_AM)));
        repository.save(new OfferedMeasure(ORG_BETA, MEASURE_2, List.of(SLOT_TUE_PM)));

        entityManager.flush();
        entityManager.clear();

        List<OfferedMeasure> alphaMeasures = repository.findByOrganizationId(ORG_ALPHA);
        assertThat(alphaMeasures).hasSize(1);
        assertThat(alphaMeasures.get(0).getMeasureId()).isEqualTo(MEASURE_1);

        List<OfferedMeasure> betaMeasures = repository.findByOrganizationId(ORG_BETA);
        assertThat(betaMeasures).hasSize(1);
        assertThat(betaMeasures.get(0).getMeasureId()).isEqualTo(MEASURE_2);

        assertThat(repository.findAllForBanco()).extracting(OfferedMeasure::getOrganizationId)
            .containsExactlyInAnyOrder(ORG_ALPHA, ORG_BETA);
    }

    @Test
    void findByOrganizationIdAndMeasureId() {
        repository.save(new OfferedMeasure(ORG_ALPHA, MEASURE_1, List.of(SLOT_MON_AM)));

        entityManager.flush();
        entityManager.clear();

        Optional<OfferedMeasure> found = repository.findByOrganizationIdAndMeasureId(ORG_ALPHA, MEASURE_1);
        assertThat(found).isPresent();
        assertThat(found.get().getOrganizationId()).isEqualTo(ORG_ALPHA);
        assertThat(found.get().getMeasureId()).isEqualTo(MEASURE_1);

        Optional<OfferedMeasure> notFound = repository.findByOrganizationIdAndMeasureId(ORG_ALPHA, MEASURE_2);
        assertThat(notFound).isEmpty();
    }

    @Test
    void enforcesUniqueConstraintOnOrganizationAndMeasure() {
        repository.save(new OfferedMeasure(ORG_ALPHA, MEASURE_1, List.of(SLOT_MON_AM)));
        entityManager.flush();

        OfferedMeasure duplicate = new OfferedMeasure(ORG_ALPHA, MEASURE_1, List.of(SLOT_TUE_PM));
        repository.save(duplicate);

        assertThatThrownBy(() -> entityManager.flush())
            .isInstanceOfAny(
                DataIntegrityViolationException.class,
                org.hibernate.exception.ConstraintViolationException.class,
                jakarta.persistence.PersistenceException.class);
    }

    @Test
    void findByMeasureIdReturnsAllProvidersOfferingMeasure() {
        repository.save(new OfferedMeasure(ORG_ALPHA, MEASURE_1, List.of(SLOT_MON_AM)));
        repository.save(new OfferedMeasure(ORG_BETA, MEASURE_1, List.of(SLOT_TUE_PM)));

        entityManager.flush();
        entityManager.clear();

        List<OfferedMeasure> offerings = repository.findByMeasureId(MEASURE_1);
        assertThat(offerings).hasSize(2);
        assertThat(offerings).extracting(OfferedMeasure::getOrganizationId)
            .containsExactlyInAnyOrder(ORG_ALPHA, ORG_BETA);
    }

    @Test
    void deleteByOrganizationIdAndMeasureIdRemovesMeasureAndSlots() {
        repository.save(new OfferedMeasure(ORG_ALPHA, MEASURE_1, List.of(SLOT_MON_AM, SLOT_TUE_PM)));
        entityManager.flush();
        entityManager.clear();

        repository.deleteByOrganizationIdAndMeasureId(ORG_ALPHA, MEASURE_1);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findByOrganizationIdAndMeasureId(ORG_ALPHA, MEASURE_1)).isEmpty();

        Integer slotCount = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM offered_measure_slots", Integer.class);
        assertThat(slotCount).isNotNull().isEqualTo(0);
    }

    @Test
    void schemaContainsNoPersonalData() {
        List<String> forbidden = List.of(
            "firstname", "lastname", "surname", "fiscalcode", "codicefiscale",
            "address", "birth", "nome", "cognome", "email", "phone", "telefono");

        List<String> columns = jdbcTemplate.queryForList(
            "SELECT LOWER(COLUMN_NAME) FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE UPPER(TABLE_NAME) IN ('OFFERED_MEASURES', 'OFFERED_MEASURE_SLOTS')",
            String.class);

        assertThat(columns).isNotEmpty();
        for (String col : columns) {
            for (String word : forbidden) {
                assertThat(col).as("Colonna %s non deve contenere %s", col, word).doesNotContain(word);
            }
        }
    }
}
