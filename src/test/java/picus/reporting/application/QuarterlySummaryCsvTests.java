package picus.reporting.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import picus.reporting.api.SectionOneAggregateView;
import picus.reporting.api.SectionOneCategoryCountView;
import picus.reporting.api.SectionOneMeasureAggregateView;
import picus.reporting.domain.RecipientCategory;

class QuarterlySummaryCsvTests {

    private static final String CATEGORY_HEADERS = "Donne;Uomini;Età < 18 anni;Età 18-29 anni;Età 30-64 anni;"
            + "Età > 65 anni;Persone con disabilità;Cittadini paesi terzi;Stranieri e minoranze;Senza dimora;"
            + "Nuclei accompagnati ai servizi pubblici;Nuclei accompagnati ai servizi privati";
    private static final String OPERATOR_HEADERS = "Cognome;Nome;Codice fiscale;Data di nascita;Luogo di nascita;"
            + "Tipo operatore;Tipo contratto;Livello;Costo orario lordo;Ore lavorate;Costo stimato;"
            + "Nuclei assistiti;Beneficiari;Accessi diretti;" + CATEGORY_HEADERS;
    private static final Map<String, Long> NO_CATEGORY_TOTALS = categoryTotals(Map.of());
    private static final Map<String, Integer> NO_ROW_CATEGORIES = rowCategories(Map.of());
    private static final OperatorSummaryTotalsView NO_OPERATOR_TOTALS =
            new OperatorSummaryTotalsView(0, BigDecimal.ZERO, BigDecimal.ZERO, 0, 0, 0, NO_CATEGORY_TOTALS);
    private static final SectionOneAggregateView NO_SECTION_ONE =
            new SectionOneAggregateView("2026-Q4", "Q4 2026", 0, List.of());

    @Test
    void startsWithBomAndUsesSemicolonAndCrLf() {
        String csv = text(render(operatorView(List.of(operator("Rossi", "Maria")), 1), SummarySection.OPERATORI));

        assertThat(csv).startsWith("﻿");
        assertThat(csv).endsWith("\r\n");
        assertThat(csv.replace("\r\n", "")).doesNotContain("\n").doesNotContain("\r");
        assertThat(csv).contains(";");
    }

    @Test
    void operatorsCsvHasExactHeaderAndTotalRowAndBirthDataFromTheTaxCode() {
        Map<RecipientCategory, Integer> rowCounts = Map.of(
                RecipientCategory.DONNE, 4,
                RecipientCategory.UOMINI, 3,
                RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 2);
        Map<RecipientCategory, Long> totalCounts = Map.of(
                RecipientCategory.DONNE, 4L,
                RecipientCategory.UOMINI, 3L,
                RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 2L);
        OperatorSummaryRowView row = new OperatorSummaryRowView("Rossi", "Maria", "RSSMRA85M01F839S",
                LocalDate.of(1985, 8, 1), "Napoli (NA)", "Assistente sociale", "Dipendente",
                "Livello B", new BigDecimal("12.50"), new BigDecimal("40"), new BigDecimal("500.00"), 3, 7, 1,
                rowCategories(rowCounts));
        OperatorSummaryTotalsView totals = new OperatorSummaryTotalsView(1, new BigDecimal("40"),
                new BigDecimal("500.00"), 3, 7, 1, categoryTotals(totalCounts));
        String csv = text(render(new QuarterlySummaryView("2026-Q4", "Q4 2026", List.of(row), totals, List.of(),
                NO_CATEGORY_TOTALS, 0, 0, 0, NO_SECTION_ONE), SummarySection.OPERATORI));

        assertThat(csv).isEqualTo("﻿"
                + OPERATOR_HEADERS + "\r\n"
                + "Rossi;Maria;RSSMRA85M01F839S;01/08/1985;Napoli (NA);"
                + "Assistente sociale;Dipendente;Livello B;12,50;40;500,00;3;7;1;4;3;0;0;0;0;0;0;0;0;2;0\r\n"
                + "TOTALE;;;;;;;;;40;500,00;3;7;1;4;3;0;0;0;0;0;0;0;0;2;0\r\n");
    }

    @Test
    void formatsDecimalsWithCommaAndNoScientificNotation() {
        OperatorSummaryRowView row = new OperatorSummaryRowView("Rossi", "Maria", null, null, null, "Tipo", "Contratto", "Livello",
                new BigDecimal("1E+2"), new BigDecimal("12.50"), null, 0, 0, 0, NO_ROW_CATEGORIES);
        String csv = text(render(operatorView(List.of(row), 1), SummarySection.OPERATORI));

        assertThat(csv).contains("Rossi;Maria;;;;Tipo;Contratto;Livello;100;12,50;;0;0;0;0;0;0;0;0;0;0;0;0;0;0;0\r\n");
        assertThat(csv).doesNotContain("E+");
    }

    @Test
    void numericCellsAreNotNeutralizedButTextCellsAre() {
        OperatorSummaryRowView row = new OperatorSummaryRowView("Rossi", "Maria", null, null, null, "-1", "Contratto", "Livello",
                new BigDecimal("-12.50"), null, null, 0, 0, 0, NO_ROW_CATEGORIES);
        String csv = text(render(operatorView(List.of(row), 1), SummarySection.OPERATORI));

        assertThat(csv).contains("Rossi;Maria;;;;'-1;Contratto;Livello;-12,50;;;0;0;0;0;0;0;0;0;0;0;0;0;0;0;0\r\n");
    }

    @Test
    void quotesFieldsWithSemicolonQuotesOrNewlines() {
        OperatorSummaryRowView row = new OperatorSummaryRowView("a;b", "di\"x", null, null, null, "", "", "", null, null, null, 0, 0, 0,
                NO_ROW_CATEGORIES);
        String csv = text(render(operatorView(List.of(row), 1), SummarySection.OPERATORI));

        assertThat(csv).contains("\"a;b\";\"di\"\"x\";;;;;;;;;;0;0;0;0;0;0;0;0;0;0;0;0;0;0;0\r\n");
    }

    @Test
    void neutralizesFormulaInjection() {
        OperatorSummaryRowView row = new OperatorSummaryRowView("=HYPERLINK(\"x\")", "+1", null, null, null, "-1", "@cmd", "\tfoo",
                null, null, null, 0, 0, 0, NO_ROW_CATEGORIES);
        String csv = text(render(operatorView(List.of(row), 1), SummarySection.OPERATORI));

        assertThat(csv).contains("\"'=HYPERLINK(\"\"x\"\")\";'+1;;;;'-1;'@cmd;'\tfoo;;;;0;0;0;0;0;0;0;0;0;0;0;0;0;0;0\r\n");
    }

    @Test
    void emptyViewProducesHeaderOnly() {
        QuarterlySummaryView empty = operatorView(List.of(), 0);
        String operators = text(render(empty, SummarySection.OPERATORI));
        String opts = text(render(new QuarterlySummaryView("2026-Q4", "Q4 2026", List.of(), NO_OPERATOR_TOTALS,
                List.of(), NO_CATEGORY_TOTALS, 0, 0, 0, NO_SECTION_ONE), SummarySection.OPT));
        String sectionOne = text(render(empty, SummarySection.SEZIONE_1));

        assertThat(operators).isEqualTo("﻿"
                + OPERATOR_HEADERS + "\r\n"
                + "TOTALE;;;;;;;;;0;0;0;0;0;0;0;0;0;0;0;0;0;0;0;0;0\r\n");
        assertThat(opts).isEqualTo("﻿"
                + "OPT;Dati quantitativi inviati;" + CATEGORY_HEADERS + ";"
                + "Subtotale dichiarato Donne + Uomini;Richieste fatte;Richieste accettate dall'erogatore\r\n"
                + "TOTALE;;0;0;0;0;0;0;0;0;0;0;0;0;0;0;0\r\n");
        assertThat(sectionOne).isEqualTo("﻿Misura;Categoria;Persone\r\n");
    }

    @Test
    void optCsvHasOneColumnPerCategoryInEnumOrder() {
        Map<String, Long> counts = Map.of(RecipientCategory.DONNE.name(), 2L, RecipientCategory.UOMINI.name(), 1L);
        OptSummaryRowView opt = new OptSummaryRowView("Opt Alfa", true, counts, 3, 5, 4);
        String csv = text(render(new QuarterlySummaryView("2026-Q4", "Q4 2026", List.of(), NO_OPERATOR_TOTALS,
                List.of(opt), categoryTotals(Map.of(RecipientCategory.DONNE, 2L, RecipientCategory.UOMINI, 1L)),
                3, 5, 4, NO_SECTION_ONE), SummarySection.OPT));

        assertThat(csv).isEqualTo("﻿"
                + "OPT;Dati quantitativi inviati;" + CATEGORY_HEADERS + ";"
                + "Subtotale dichiarato Donne + Uomini;Richieste fatte;Richieste accettate dall'erogatore\r\n"
                + "Opt Alfa;Sì;2;1;0;0;0;0;0;0;0;0;0;0;3;5;4\r\n"
                + "TOTALE;;2;1;0;0;0;0;0;0;0;0;0;0;3;5;4\r\n");
    }

    @Test
    void sectionOneCsvHasOneRowPerMeasureAndCategory() {
        SectionOneAggregateView sectionOne = new SectionOneAggregateView("2026-Q4", "Q4 2026", 2, List.of(
                new SectionOneMeasureAggregateView(UUID.randomUUID(), "Pasti", List.of(
                        new SectionOneCategoryCountView("DONNE", "Donne", 4),
                        new SectionOneCategoryCountView("ETA_UNDER_18", "Età < 18 anni", 2)))));
        String csv = text(render(new QuarterlySummaryView("2026-Q4", "Q4 2026", List.of(), NO_OPERATOR_TOTALS,
                List.of(), NO_CATEGORY_TOTALS, 0, 0, 0, sectionOne), SummarySection.SEZIONE_1));

        assertThat(csv).isEqualTo("﻿Misura;Categoria;Persone\r\n"
                + "Pasti;Donne;4\r\n"
                + "Pasti;Età < 18 anni;2\r\n");
    }

    @Test
    void slugRoundTripAndUnknownSlugIsEmpty() {
        for (SummarySection section : SummarySection.values()) {
            assertThat(SummarySection.fromSlug(section.slug())).contains(section);
        }
        assertThat(SummarySection.fromSlug("nope")).isEqualTo(Optional.empty());
    }

    private static byte[] render(QuarterlySummaryView view, SummarySection section) {
        return QuarterlySummaryCsv.render(view, section);
    }

    private static String text(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static OperatorSummaryRowView operator(String lastName, String firstName) {
        return new OperatorSummaryRowView(lastName, firstName, null, null, null, "Tipo", "Contratto", "Livello",
                new BigDecimal("10"), new BigDecimal("2"), new BigDecimal("20"), 1, 1, 0, NO_ROW_CATEGORIES);
    }

    private static QuarterlySummaryView operatorView(List<OperatorSummaryRowView> rows, int sheetCount) {
        OperatorSummaryTotalsView totals = sheetCount == 0 ? NO_OPERATOR_TOTALS
                : new OperatorSummaryTotalsView(sheetCount, new BigDecimal("40"), new BigDecimal("500.00"), 3, 7, 1,
                        NO_CATEGORY_TOTALS);
        return new QuarterlySummaryView("2026-Q4", "Q4 2026", rows, totals, List.of(), NO_CATEGORY_TOTALS, 0, 0, 0,
                NO_SECTION_ONE);
    }

    private static Map<String, Integer> rowCategories(Map<RecipientCategory, Integer> counts) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (RecipientCategory category : RecipientCategory.values()) {
            result.put(category.name(), counts.getOrDefault(category, 0));
        }
        return result;
    }

    private static Map<String, Long> categoryTotals(Map<RecipientCategory, Long> counts) {
        Map<String, Long> totals = new LinkedHashMap<>();
        for (RecipientCategory category : RecipientCategory.values()) {
            totals.put(category.name(), counts.getOrDefault(category, 0L));
        }
        return totals;
    }
}
