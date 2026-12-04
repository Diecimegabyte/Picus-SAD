package picus.reporting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import picus.reporting.domain.SectionOneReport.MeasureCategoryKey;

class SectionOneReportTests {

    private static final UUID ORG = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID ACTOR = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");
    private static final UUID OTHER_ACTOR = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000002");
    private static final UUID MEASURE = UUID.fromString("bbbbbbbb-0000-0000-0000-000000000001");
    private static final ReportingQuarter Q4 = new ReportingQuarter(2026, 4);

    @Test
    void draftStoresOnlyPositiveCountsAndAllowsUpdates() {
        Instant t1 = Instant.parse("2026-11-25T10:00:00Z");
        Instant t2 = Instant.parse("2026-11-25T11:00:00Z");

        SectionOneReport report = SectionOneReport.draft(
                ORG,
                Q4,
                Map.of(
                        new MeasureCategoryKey(MEASURE, RecipientCategory.DONNE), 12,
                        new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_UNDER_18), 0),
                ACTOR,
                t1);

        assertThat(report.getStatus()).isEqualTo(SubmissionStatus.DRAFT);
        assertThat(report.isSubmitted()).isFalse();
        assertThat(report.getEntries()).hasSize(1);
        assertThat(report.countFor(MEASURE, RecipientCategory.DONNE)).isEqualTo(12);
        assertThat(report.countFor(MEASURE, RecipientCategory.ETA_UNDER_18)).isZero();

        report.updateDraft(
                Map.of(new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_UNDER_18), 5),
                OTHER_ACTOR,
                t2);

        assertThat(report.getEntries()).hasSize(1);
        assertThat(report.countFor(MEASURE, RecipientCategory.DONNE)).isZero();
        assertThat(report.countFor(MEASURE, RecipientCategory.ETA_UNDER_18)).isEqualTo(5);
        assertThat(report.getUpdatedAt()).isEqualTo(t2);
        assertThat(report.getUpdatedByAccountId()).isEqualTo(OTHER_ACTOR);
    }

    @Test
    void submitLocksReportAndIgnoresSubsequentSubmissions() {
        Instant t1 = Instant.parse("2026-11-25T10:00:00Z");
        Instant t2 = Instant.parse("2026-11-25T12:00:00Z");
        Instant t3 = Instant.parse("2026-11-25T13:00:00Z");

        SectionOneReport report = SectionOneReport.draft(ORG, Q4, Map.of(), ACTOR, t1);
        boolean first = report.submit(
                Map.of(new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_OVER_65), 7),
                ACTOR,
                t2);
        boolean secondIdentical = report.submit(
                Map.of(new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_OVER_65), 7),
                OTHER_ACTOR,
                t3);

        assertThat(first).isTrue();
        assertThat(secondIdentical).isFalse();
        assertThat(report.isSubmitted()).isTrue();
        assertThat(report.getSubmittedAt()).isEqualTo(t2);
        assertThat(report.getSubmittedByAccountId()).isEqualTo(ACTOR);
        assertThat(report.countFor(MEASURE, RecipientCategory.ETA_OVER_65)).isEqualTo(7);

        assertThatThrownBy(() -> report.submit(
                Map.of(new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_OVER_65), 99),
                OTHER_ACTOR,
                t3))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("già stata inviata e non può essere modificata");
        assertThat(report.countFor(MEASURE, RecipientCategory.ETA_OVER_65)).isEqualTo(7);
        assertThat(report.getSubmittedAt()).isEqualTo(t2);

        assertThatThrownBy(() -> report.updateDraft(Map.of(), OTHER_ACTOR, t3))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsNegativeOrExcessiveCounts() {
        Instant now = Instant.parse("2026-11-25T10:00:00Z");

        assertThatThrownBy(() -> SectionOneReport.draft(
                ORG, Q4, Map.of(new MeasureCategoryKey(MEASURE, RecipientCategory.DONNE), -1), ACTOR, now))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SectionOneReport.draft(
                ORG, Q4, Map.of(new MeasureCategoryKey(MEASURE, RecipientCategory.DONNE), SectionOneEntry.MAX_COUNT + 1),
                ACTOR, now))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SectionOneEntry(MEASURE, RecipientCategory.DONNE, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
