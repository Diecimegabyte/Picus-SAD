package picus.reporting.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReport.MeasureCategoryKey;
import picus.reporting.domain.SectionOneReportRepository;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:reporting-s1-jpa")
@Transactional
class JpaSectionOneReportRepositoryTests {

    @Autowired
    private SectionOneReportRepository repository;

    @Test
    void persistsReloadsAndEnforcesUniqueOptQuarterConstraint() {
        UUID optId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID measureId = UUID.randomUUID();
        ReportingQuarter q3 = new ReportingQuarter(2026, 3);
        ReportingQuarter q4 = new ReportingQuarter(2026, 4);
        Instant now = Instant.parse("2026-11-26T00:00:00Z");

        SectionOneReport r3 = SectionOneReport.draft(
                optId, q3, Map.of(new MeasureCategoryKey(measureId, RecipientCategory.DONNE), 14), actorId, now);
        r3.submit(Map.of(new MeasureCategoryKey(measureId, RecipientCategory.DONNE), 14), actorId, now);
        repository.save(r3);

        SectionOneReport r4 = SectionOneReport.draft(
                optId, q4, Map.of(new MeasureCategoryKey(measureId, RecipientCategory.ETA_UNDER_18), 6), actorId, now);
        repository.save(r4);

        List<SectionOneReport> history = repository.findByOrganizationIdOrderByQuarterDesc(optId);
        assertThat(history).extracting(r -> r.getQuarter().code()).containsExactly("2026-Q4", "2026-Q3");

        assertThat(repository.findByQuarter(q3))
                .singleElement()
                .satisfies(found -> assertThat(found.isSubmitted()).isTrue());
        assertThat(repository.findByQuarter(q4))
                .singleElement()
                .satisfies(found -> assertThat(found.isSubmitted()).isFalse());

        SectionOneReport duplicate = SectionOneReport.draft(optId, q4, Map.of(), actorId, now);
        assertThatThrownBy(() -> {
            repository.save(duplicate);
            // Force flush via query to trigger unique constraint uk_section_one_org_quarter.
            repository.findByQuarter(q4);
        }).isInstanceOf(DataIntegrityViolationException.class);
    }
}
