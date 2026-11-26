package picus.reporting.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.ReportingQuarter;

/**
 * Adattatore Spring Data JPA per {@link OperatorQuarterlySheet} (US-15, ADR-004, ADR-011).
 * Carica in modo esplicito le collezioni con {@link EntityGraph} ({@code open-in-view: false}).
 */
public interface JpaOperatorQuarterlySheetRepository
        extends JpaRepository<OperatorQuarterlySheet, UUID>, OperatorQuarterlySheetRepository {

    @Override
    @EntityGraph(attributePaths = {"categoryEntries", "networkNodes"})
    @Query("select s from OperatorQuarterlySheet s "
            + "where s.operatorAccountId = :operatorAccountId and s.quarter = :quarter")
    Optional<OperatorQuarterlySheet> findByOperatorAccountIdAndQuarter(
            @Param("operatorAccountId") UUID operatorAccountId,
            @Param("quarter") ReportingQuarter quarter);

    @Override
    @EntityGraph(attributePaths = {"categoryEntries", "networkNodes"})
    @Query("select s from OperatorQuarterlySheet s "
            + "where s.operatorAccountId = :operatorAccountId "
            + "order by s.quarter.reportYear desc, s.quarter.quarterNumber desc")
    List<OperatorQuarterlySheet> findByOperatorAccountIdOrderByQuarterDesc(
            @Param("operatorAccountId") UUID operatorAccountId);

    @Override
    @EntityGraph(attributePaths = {"categoryEntries", "networkNodes"})
    @Query("select s from OperatorQuarterlySheet s where s.quarter = :quarter")
    List<OperatorQuarterlySheet> findByQuarter(@Param("quarter") ReportingQuarter quarter);

    @Override
    @EntityGraph(attributePaths = {"categoryEntries", "networkNodes"})
    @Query("select s from OperatorQuarterlySheet s where s.id = :id")
    Optional<OperatorQuarterlySheet> findById(@Param("id") UUID id);
}
