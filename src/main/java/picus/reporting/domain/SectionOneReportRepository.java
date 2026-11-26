package picus.reporting.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto di persistenza per le dichiarazioni di Sezione 1 (US-21, ADR-011).
 *
 * <p>L'isolamento dei dati delle OPT (QS-01, AB-01) è garantito richiedendo {@code organizationId}
 * in tutte le query destinate all'area OPT.
 */
public interface SectionOneReportRepository {

    Optional<SectionOneReport> findByOrganizationIdAndQuarter(UUID organizationId, ReportingQuarter quarter);

    List<SectionOneReport> findByOrganizationIdOrderByQuarterDesc(UUID organizationId);

    List<SectionOneReport> findByQuarter(ReportingQuarter quarter);

    List<SectionOneReport> findByQuarterAndStatus(ReportingQuarter quarter, SubmissionStatus status);

    SectionOneReport save(SectionOneReport report);
}
