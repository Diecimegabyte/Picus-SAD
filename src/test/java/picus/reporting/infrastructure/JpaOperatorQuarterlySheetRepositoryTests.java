package picus.reporting.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import picus.reporting.domain.OperatorContractLevel;
import picus.reporting.domain.OperatorContractType;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;
import picus.reporting.domain.ServiceNetworkNode;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:reporting-op-sheet-jpa")
@Transactional
class JpaOperatorQuarterlySheetRepositoryTests {

    @Autowired
    private OperatorQuarterlySheetRepository repository;

    @Test
    void persistsReloadsCollectionsAndEnforcesUniqueOperatorQuarterConstraint() {
        UUID operatorId = UUID.randomUUID();
        ReportingQuarter q2 = new ReportingQuarter(2026, 2);
        ReportingQuarter q3 = new ReportingQuarter(2026, 3);
        Instant now = Instant.parse("2026-10-05T10:00:00Z");
        LocalDate today = LocalDate.of(2026, 10, 5);

        OperatorSheetContent content = new OperatorSheetContent(
                "Giulia",
                "Verdi",
                "Salerno",
                LocalDate.of(1990, 3, 12),
                "VRDGLI90C52H703W",
                OperatorEmploymentType.ESTERNO_TERRITORIO,
                OperatorContractType.PRESTAZIONE_OPERA,
                OperatorContractLevel.D2,
                new BigDecimal("30.00"),
                new BigDecimal("85.50"),
                9,
                14,
                3,
                Map.of(
                        SectionOneCategory.DONNE, 8,
                        SectionOneCategory.PERSONE_CON_DISABILITA, 4),
                Set.of(ServiceNetworkNode.ASL_SERVIZI_SANITARI, ServiceNetworkNode.ETS_TERZO_SETTORE),
                "Raccordo con consultorio e parrocchia.",
                true,
                "Giulia Verdi");

        OperatorQuarterlySheet s2 = OperatorQuarterlySheet.draft(operatorId, q2, content, operatorId, now, today);
        s2.submit(content, operatorId, now, today);
        repository.save(s2);

        OperatorQuarterlySheet s3 = OperatorQuarterlySheet.draft(operatorId, q3, content, operatorId, now, today);
        repository.save(s3);

        List<OperatorQuarterlySheet> history = repository.findByOperatorAccountIdOrderByQuarterDesc(operatorId);
        assertThat(history).extracting(s -> s.getQuarter().code()).containsExactly("2026-Q3", "2026-Q2");

        OperatorQuarterlySheet reloaded = repository.findById(s2.getId()).orElseThrow();
        assertThat(reloaded.isSubmitted()).isTrue();
        assertThat(reloaded.getNetworkNodes()).containsExactlyInAnyOrder(
                ServiceNetworkNode.ASL_SERVIZI_SANITARI, ServiceNetworkNode.ETS_TERZO_SETTORE);
        assertThat(reloaded.countFor(SectionOneCategory.DONNE)).isEqualTo(8);
        assertThat(reloaded.countFor(SectionOneCategory.PERSONE_CON_DISABILITA)).isEqualTo(4);

        OperatorQuarterlySheet duplicate = OperatorQuarterlySheet.draft(operatorId, q3, content, operatorId, now, today);
        assertThatThrownBy(() -> {
            repository.save(duplicate);
            repository.findByQuarter(q3);
        }).isInstanceOf(DataIntegrityViolationException.class);
    }
}
