package picus.requests.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HistoryFilterTests {

    @Test
    void normalizesMissingNegativeNonNumericAndOverflowingPages() {
        assertThat(HistoryFilter.parsePage(null)).isZero();
        assertThat(HistoryFilter.parsePage("")).isZero();
        assertThat(HistoryFilter.parsePage("   ")).isZero();
        assertThat(HistoryFilter.parsePage("abc")).isZero();
        assertThat(HistoryFilter.parsePage("1.5")).isZero();
        assertThat(HistoryFilter.parsePage("-1")).isZero();
        assertThat(HistoryFilter.parsePage("-999999999999")).isZero();
        assertThat(HistoryFilter.parsePage("0")).isZero();
        assertThat(HistoryFilter.parsePage("3")).isEqualTo(3);
        assertThat(HistoryFilter.parsePage("100000000")).isEqualTo(100_000_000);
        assertThat(HistoryFilter.parsePage(String.valueOf(Integer.MAX_VALUE))).isEqualTo(Integer.MAX_VALUE);
        assertThat(HistoryFilter.parsePage("999999999999")).isEqualTo(Integer.MAX_VALUE);
    }
}
