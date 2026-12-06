package picus.reporting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.HashMap;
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
    void draftStoresExplicitCountsIncludingZerosAndAllowsUpdates() {
        Instant t1 = Instant.parse("2026-11-25T10:00:00Z");
        Instant t2 = Instant.parse("2026-11-25T11:00:00Z");

        Map<MeasureCategoryKey, Integer> initial = new HashMap<>();
        initial.put(new MeasureCategoryKey(MEASURE, RecipientCategory.DONNE), 12);
        initial.put(new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_UNDER_18), 0);
        initial.put(new MeasureCategoryKey(MEASURE, RecipientCategory.UOMINI), null);

        SectionOneReport report = SectionOneReport.draft(ORG, Q4, initial, ACTOR, t1);

        assertThat(report.getStatus()).isEqualTo(SubmissionStatus.DRAFT);
        assertThat(report.isSubmitted()).isFalse();
        assertThat(report.getEntries()).containsExactlyInAnyOrder(
                new SectionOneEntry(MEASURE, RecipientCategory.DONNE, 12),
                new SectionOneEntry(MEASURE, RecipientCategory.ETA_UNDER_18, 0));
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
        assertThat(new SectionOneEntry(MEASURE, RecipientCategory.DONNE, 0).getPeopleCount()).isZero();
        assertThatThrownBy(() -> new SectionOneEntry(MEASURE, RecipientCategory.DONNE, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SectionOneEntry(MEASURE, RecipientCategory.DONNE, SectionOneEntry.MAX_COUNT + 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void submitEnforcesGenderAndAgePartitionEqualityPerMeasureWhileDraftAllowsPartialCounts() {
        Instant t1 = Instant.parse("2026-11-25T10:00:00Z");
        Instant t2 = Instant.parse("2026-11-25T11:00:00Z");
        UUID otherMeasure = UUID.fromString("bbbbbbbb-0000-0000-0000-000000000002");

        Map<MeasureCategoryKey, Integer> mismatched = Map.of(
                new MeasureCategoryKey(MEASURE, RecipientCategory.DONNE), 5,
                new MeasureCategoryKey(MEASURE, RecipientCategory.UOMINI), 3,
                new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_UNDER_18), 10,
                new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_30_64), 10);

        // Bozza accetta conteggi parziali / sbilanciati tra Genere ed Età.
        SectionOneReport report = SectionOneReport.draft(ORG, Q4, mismatched, ACTOR, t1);
        report.updateDraft(mismatched, ACTOR, t1);

        // Invio rifiuta lo sbilancio sulla stessa misura (sia senza sia con nome misura).
        assertThatThrownBy(() -> report.submit(mismatched, ACTOR, t2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Genere = 8")
                .hasMessageContaining("Età = 20");
        assertThat(report.isSubmitted()).isFalse();

        assertThatThrownBy(() -> report.submit(mismatched, ACTOR, t2, id -> "Accoglienza e ascolto"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Accoglienza e ascolto")
                .hasMessageContaining("Genere = 8")
                .hasMessageContaining("Età = 20");
        assertThat(report.isSubmitted()).isFalse();

        // Quando Genere == Età sulla stessa misura (e un'altra misura compila un solo gruppo o solo Condizione/Nuclei),
        // l'invio va a buon fine.
        Map<MeasureCategoryKey, Integer> balanced = Map.of(
                new MeasureCategoryKey(MEASURE, RecipientCategory.DONNE), 5,
                new MeasureCategoryKey(MEASURE, RecipientCategory.UOMINI), 3,
                new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_UNDER_18), 2,
                new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_30_64), 6,
                new MeasureCategoryKey(MEASURE, RecipientCategory.STRANIERI_E_MINORANZE), 4,
                new MeasureCategoryKey(MEASURE, RecipientCategory.NUCLEI_SERVIZI_PUBBLICI), 3,
                new MeasureCategoryKey(otherMeasure, RecipientCategory.ETA_OVER_65), 9);

        assertThat(report.submit(balanced, ACTOR, t2, id -> "Accoglienza e ascolto")).isTrue();
        assertThat(report.isSubmitted()).isTrue();
    }

    @Test
    void explicitZerosCountInThePartitionCheckButAreNotStored() {
        Instant t = Instant.parse("2026-11-25T10:00:00Z");
        // Donne = 0 e Uomini = 0 compilati: Genere = 0 non quadra con Età = 5.
        Map<MeasureCategoryKey, Integer> zeros = Map.of(
                new MeasureCategoryKey(MEASURE, RecipientCategory.DONNE), 0,
                new MeasureCategoryKey(MEASURE, RecipientCategory.UOMINI), 0,
                new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_18_29), 5);
        SectionOneReport report = SectionOneReport.draft(ORG, Q4, zeros, ACTOR, t);
        assertThat(report.getEntries()).hasSize(3);

        assertThatThrownBy(() -> report.submit(zeros, ACTOR, t))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Genere = 0")
                .hasMessageContaining("Età = 5");
        assertThat(report.isSubmitted()).isFalse();

        // Campi vuoti (null): Genere non è compilato e l'invio passa; gli zeri non diventano voci alla consegna.
        Map<MeasureCategoryKey, Integer> blanks = new HashMap<>(zeros);
        blanks.put(new MeasureCategoryKey(MEASURE, RecipientCategory.DONNE), null);
        blanks.put(new MeasureCategoryKey(MEASURE, RecipientCategory.UOMINI), null);
        assertThat(report.submit(blanks, ACTOR, t)).isTrue();
        assertThat(report.getEntries()).singleElement()
                .satisfies(e -> assertThat(e.getCategory()).isEqualTo(RecipientCategory.ETA_18_29));

        // Consegna quadrata contenente uno zero esplicito: passa e salva solo le voci positive.
        Map<MeasureCategoryKey, Integer> balancedWithZero = Map.of(
                new MeasureCategoryKey(MEASURE, RecipientCategory.DONNE), 5,
                new MeasureCategoryKey(MEASURE, RecipientCategory.UOMINI), 0,
                new MeasureCategoryKey(MEASURE, RecipientCategory.ETA_18_29), 5);
        SectionOneReport balancedReport = SectionOneReport.draft(ORG, Q4, balancedWithZero, ACTOR, t);
        assertThat(balancedReport.submit(balancedWithZero, ACTOR, t)).isTrue();
        assertThat(balancedReport.getEntries()).containsExactlyInAnyOrder(
                new SectionOneEntry(MEASURE, RecipientCategory.DONNE, 5),
                new SectionOneEntry(MEASURE, RecipientCategory.ETA_18_29, 5));
    }
}
