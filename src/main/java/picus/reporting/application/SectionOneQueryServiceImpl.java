package picus.reporting.application;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import picus.reporting.api.SectionOneAggregateView;
import picus.reporting.api.SectionOneQueryService;
import picus.reporting.domain.ReportingQuarter;

/**
 * Implementazione pubblica del contratto {@link SectionOneQueryService} esposto da {@code reporting}
 * (US-21, ADR-011).
 */
@Service
@RequiredArgsConstructor
class SectionOneQueryServiceImpl implements SectionOneQueryService {

    private final SectionOneService sectionOneService;

    @Override
    public SectionOneAggregateView aggregateForQuarter(int year, int quarter) {
        return sectionOneService.aggregateForApi(new ReportingQuarter(year, quarter));
    }
}
