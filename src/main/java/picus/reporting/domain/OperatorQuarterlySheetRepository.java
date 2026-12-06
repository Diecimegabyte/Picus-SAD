package picus.reporting.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto di persistenza per le schede trimestrali degli operatori pagati dal Banco (US-15, ADR-011).
 *
 * <p>L'isolamento dei dati personali e contrattuali dell'operatore (QS-04, US-16) impone che tutte
 * le query lato operatore filtrino obbligatoriamente per {@code operatorAccountId}.
 */
public interface OperatorQuarterlySheetRepository {

    Optional<OperatorQuarterlySheet> findByOperatorAccountIdAndQuarter(
            UUID operatorAccountId, ReportingQuarter quarter);

    List<OperatorQuarterlySheet> findByOperatorAccountIdOrderByQuarterDesc(UUID operatorAccountId);

    List<OperatorQuarterlySheet> findByQuarter(ReportingQuarter quarter);

    Optional<OperatorQuarterlySheet> findById(UUID id);

    OperatorQuarterlySheet save(OperatorQuarterlySheet sheet);

    void delete(OperatorQuarterlySheet sheet);
}