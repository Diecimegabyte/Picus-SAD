package picus.reporting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReportingQuarterTests {

    @Test
    void parsesFormatsAndOrdersQuarters() {
        ReportingQuarter q1 = ReportingQuarter.parse("2026-Q1");
        ReportingQuarter q4 = ReportingQuarter.parse(" 2026-q4 ");

        assertThat(q1.code()).isEqualTo("2026-Q1");
        assertThat(q1.label()).isEqualTo("1° trimestre 2026");
        assertThat(q4.code()).isEqualTo("2026-Q4");
        assertThat(q4.label()).isEqualTo("4° trimestre 2026");
        assertThat(q1).isLessThan(q4);
        assertThat(q1.previous()).isEqualTo(new ReportingQuarter(2025, 4));
        assertThat(q4.previous()).isEqualTo(new ReportingQuarter(2026, 3));
        assertThat(q1.isClosedAt(q4)).isTrue();
        assertThat(q4.isClosedAt(q4)).isFalse();
        assertThat(q4.isFutureAt(q1)).isTrue();
        assertThat(q4.isFutureAt(q4)).isFalse();
        assertThat(q1.endDate()).isEqualTo(LocalDate.of(2026, 3, 31));
        assertThat(ReportingQuarter.parse("2026-Q2").endDate()).isEqualTo(LocalDate.of(2026, 6, 30));
        assertThat(ReportingQuarter.parse("2026-Q3").endDate()).isEqualTo(LocalDate.of(2026, 9, 30));
        assertThat(q4.endDate()).isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(ReportingQuarter.parse("2026-Q3").submissionDeadline(7)).isEqualTo(LocalDate.of(2026, 10, 7));
    }

    @Test
    void mapsDatesAndBuildsRecentQuartersList() {
        assertThat(ReportingQuarter.of(LocalDate.of(2026, 1, 15))).isEqualTo(new ReportingQuarter(2026, 1));
        assertThat(ReportingQuarter.of(LocalDate.of(2026, 4, 1))).isEqualTo(new ReportingQuarter(2026, 2));
        assertThat(ReportingQuarter.of(LocalDate.of(2026, 9, 30))).isEqualTo(new ReportingQuarter(2026, 3));
        assertThat(ReportingQuarter.of(LocalDate.of(2026, 11, 26))).isEqualTo(new ReportingQuarter(2026, 4));
        assertThat(ReportingQuarter.current(ZoneId.of("Europe/Rome"))).isNotNull();

        List<ReportingQuarter> recent = ReportingQuarter.recentQuarters(new ReportingQuarter(2026, 2), 4);
        assertThat(recent).extracting(ReportingQuarter::code)
                .containsExactly("2026-Q2", "2026-Q1", "2025-Q4", "2025-Q3");
    }

    @Test
    void startAndEndInstantsUseRomeMidnight() {
        ReportingQuarter q1 = new ReportingQuarter(2026, 1);
        assertThat(q1.startInstant()).isEqualTo(Instant.parse("2025-12-31T23:00:00Z")); // CET
        assertThat(q1.endInstant()).isEqualTo(Instant.parse("2026-03-31T22:00:00Z"));   // CEST
        assertThat(new ReportingQuarter(2026, 4).endInstant()).isEqualTo(Instant.parse("2026-12-31T23:00:00Z"));
        assertThat(q1.endInstant()).isEqualTo(new ReportingQuarter(2026, 2).startInstant());
    }

    @Test
    void rejectsInvalidYearsQuartersAndStrings() {
        assertThatThrownBy(() -> new ReportingQuarter(2019, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ReportingQuarter(2101, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ReportingQuarter(2026, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ReportingQuarter(2026, 5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ReportingQuarter.parse(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ReportingQuarter.parse("   ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ReportingQuarter.parse("2026-Q9")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ReportingQuarter.recentQuarters(new ReportingQuarter(2026, 1), 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ReportingQuarter(2026, 1).submissionDeadline(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
