package picus.reporting.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReportRepository;
import picus.reporting.domain.SubmissionStatus;

/**
 * Adattatore Spring Data JPA per {@link SectionOneReport} (US-21, ADR-004, ADR-011).
 * Usa solo JPQL con caricamento esplicito delle voci aggregate ({@code open-in-view: false}).
 */
public interface JpaSectionOneReportRepository
        extends JpaRepository<SectionOneReport, UUID>, SectionOneReportRepository {

    @Override
    @Query("select distinct r from SectionOneReport r left join fetch r.entries "
            + "where r.organizationId = :organizationId and r.quarter = :quarter")
    Optional<SectionOneReport> findByOrganizationIdAndQuarter(
            @Param("organizationId") UUID organizationId,
            @Param("quarter") ReportingQuarter quarter);

    @Override
    @Query("select distinct r from SectionOneReport r left join fetch r.entries "
            + "where r.organizationId = :organizationId "
            + "order by r.quarter.reportYear desc, r.quarter.quarterNumber desc")
    List<SectionOneReport> findByOrganizationIdOrderByQuarterDesc(@Param("organizationId") UUID organizationId);

    @Override
    @Query("select distinct r from SectionOneReport r left join fetch r.entries where r.quarter = :quarter")
    List<SectionOneReport> findByQuarter(@Param("quarter") ReportingQuarter quarter);

    @Override
    @Query("select distinct r from SectionOneReport r left join fetch r.entries "
            + "where r.quarter = :quarter and r.status = :status")
    List<SectionOneReport> findByQuarterAndStatus(
            @Param("quarter") ReportingQuarter quarter,
            @Param("status") SubmissionStatus status);
}
