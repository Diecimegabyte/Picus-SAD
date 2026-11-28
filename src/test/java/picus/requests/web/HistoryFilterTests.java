package picus.requests.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import picus.requests.application.RequestService;

class HistoryFilterTests {

    @Test
    void normalizesMissingNegativeNonNumericAndOutOfRangePages() {
        assertThat(HistoryFilter.parsePage(null)).isZero();
        assertThat(HistoryFilter.parsePage("")).isZero();
        assertThat(HistoryFilter.parsePage("   ")).isZero();
        assertThat(HistoryFilter.parsePage("abc")).isZero();
        assertThat(HistoryFilter.parsePage("1.5")).isZero();
        assertThat(HistoryFilter.parsePage("-1")).isZero();
        assertThat(HistoryFilter.parsePage("-999999999999")).isZero();
        assertThat(HistoryFilter.parsePage("0")).isZero();
        assertThat(HistoryFilter.parsePage("3")).isEqualTo(3);
        assertThat(HistoryFilter.parsePage(String.valueOf(RequestService.MAX_HISTORY_PAGE)))
            .isEqualTo(RequestService.MAX_HISTORY_PAGE);
        assertThat(HistoryFilter.parsePage(String.valueOf(RequestService.MAX_HISTORY_PAGE + 1)))
            .isEqualTo(RequestService.MAX_HISTORY_PAGE + 1);
        assertThat(HistoryFilter.parsePage("100000000"))
            .isEqualTo(RequestService.MAX_HISTORY_PAGE + 1);
        assertThat(HistoryFilter.parsePage(String.valueOf(Integer.MAX_VALUE)))
            .isEqualTo(RequestService.MAX_HISTORY_PAGE + 1);
        assertThat(HistoryFilter.parsePage("999999999999"))
            .isEqualTo(RequestService.MAX_HISTORY_PAGE + 1);
    }
}
