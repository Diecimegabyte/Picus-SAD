package picus.reporting.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import picus.reporting.domain.ReportingQuarter;

class ReportingQuarterSupportTests {

    private static final ReportingQuarter CURRENT = new ReportingQuarter(2031, 2);

    @Test
    void yearAndQuarterFromThePickerWinOverTheQuarterCode() {
        assertThat(ReportingQuarterSupport.parseQuarterOr400("2026-Q1", 2028, 3, CURRENT))
                .isEqualTo(new ReportingQuarter(2028, 3));
        assertThat(ReportingQuarterSupport.parseQuarterOr400("2026-Q1", null, null, CURRENT))
                .isEqualTo(new ReportingQuarter(2026, 1));
        assertThat(ReportingQuarterSupport.parseQuarterOr400(null, 2028, null, CURRENT)).isEqualTo(CURRENT);
    }

    @Test
    void invalidYearOrQuarterIsABadRequest() {
        assertThatThrownBy(() -> ReportingQuarterSupport.parseQuarterOr400(null, 2028, 5, CURRENT))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> ReportingQuarterSupport.parseQuarterOr400(null, 1999, 1, CURRENT))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> ReportingQuarterSupport.parseQuarterOr400("2026-Q9", null, null, CURRENT))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void yearsGrowByOnePerYearAndIncludeAYearReachedByLink() {
        // Dopo cinque anni la tendina ha sei voci, non venti trimestri.
        assertThat(ReportingQuarterSupport.selectableYears(CURRENT, CURRENT))
                .containsExactly(2031, 2030, 2029, 2028, 2027, 2026);
        assertThat(ReportingQuarterSupport.selectableYears(new ReportingQuarter(2024, 4), new ReportingQuarter(2026, 4)))
                .containsExactly(2026, 2025, 2024);
        assertThat(ReportingQuarterSupport.selectableYears(new ReportingQuarter(2027, 1), new ReportingQuarter(2026, 4)))
                .containsExactly(2027, 2026);
    }
}
