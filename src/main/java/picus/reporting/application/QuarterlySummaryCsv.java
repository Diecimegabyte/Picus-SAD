package picus.reporting.application;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import picus.reporting.api.SectionOneAggregateView;
import picus.reporting.api.SectionOneCategoryCountView;
import picus.reporting.api.SectionOneMeasureAggregateView;
import picus.reporting.domain.SectionOneCategory;

/**
 * Traduce il riepilogo trimestrale in CSV per il Banco (US-17): UTF-8 con BOM, separatore {@code ;}, fine riga
 * {@code \r\n}, decimali con la virgola. Le celle di testo sono neutralizzate contro la formula injection
 * (prefisso {@code '}) e quotate secondo RFC 4180, perché contengono nomi digitati dagli utenti.
 */
public final class QuarterlySummaryCsv {

    private static final String BOM = "﻿";
    private static final String EOL = "\r\n";
    private static final String FORMULA_PREFIXES = "=+-@\t\r";

    private QuarterlySummaryCsv() {
    }

    /**
     * @param view riepilogo trimestrale già calcolato
     * @param section sezione da esportare
     * @return il file CSV in UTF-8 con BOM
     */
    public static byte[] render(QuarterlySummaryView view, SummarySection section) {
        StringBuilder out = new StringBuilder(BOM);
        switch (section) {
            case OPERATORI -> renderOperators(view, out);
            case OPT -> renderOpts(view, out);
            case SEZIONE_1 -> renderSectionOne(view.sectionOne(), out);
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void renderOperators(QuarterlySummaryView view, StringBuilder out) {
        line(out, List.of("Cognome", "Nome", "Tipo operatore", "Tipo contratto", "Livello", "Costo orario lordo",
                "Ore lavorate", "Costo stimato", "Nuclei assistiti", "Beneficiari", "Accessi diretti"));
        for (OperatorSummaryRowView row : view.operators()) {
            line(out, Arrays.asList(row.lastName(), row.firstName(), row.operatorTypeLabel(), row.contractType(),
                    row.contractLevel(), decimal(row.hourlyGrossCost()), decimal(row.hoursWorked()),
                    decimal(row.estimatedCost()), String.valueOf(row.assistedHouseholds()),
                    String.valueOf(row.totalBeneficiaries()), String.valueOf(row.directAccesses())));
        }
        OperatorSummaryTotalsView totals = view.operatorTotals();
        line(out, Arrays.asList("TOTALE", "", "", "", "", "", decimal(totals.hoursWorked()),
                decimal(totals.estimatedCost()), String.valueOf(totals.assistedHouseholds()),
                String.valueOf(totals.totalBeneficiaries()), String.valueOf(totals.directAccesses())));
    }

    private static void renderOpts(QuarterlySummaryView view, StringBuilder out) {
        List<String> header = new ArrayList<>(List.of("OPT", "Sezione 1 inviata"));
        for (SectionOneCategory category : SectionOneCategory.values()) {
            header.add(category.getLabel());
        }
        header.addAll(List.of("Assistiti totali", "Richieste fatte", "Richieste accettate dall'erogatore"));
        line(out, header);

        long[] categoryTotals = new long[SectionOneCategory.values().length];
        long assistedTotal = 0;
        for (OptSummaryRowView row : view.opts()) {
            List<String> cells = new ArrayList<>(Arrays.asList(row.optName(),
                    row.sectionOneSubmitted() ? "Sì" : "No"));
            int index = 0;
            for (SectionOneCategory category : SectionOneCategory.values()) {
                long count = row.assistedByCategory().getOrDefault(category.name(), 0L);
                categoryTotals[index++] += count;
                cells.add(String.valueOf(count));
            }
            assistedTotal += row.assistedTotal();
            cells.add(String.valueOf(row.assistedTotal()));
            cells.add(String.valueOf(row.requestsCreated()));
            cells.add(String.valueOf(row.requestsAccepted()));
            line(out, cells);
        }

        List<String> total = new ArrayList<>(Arrays.asList("TOTALE", ""));
        for (long count : categoryTotals) {
            total.add(String.valueOf(count));
        }
        total.add(String.valueOf(assistedTotal));
        total.add(String.valueOf(view.totalRequestsCreated()));
        total.add(String.valueOf(view.totalRequestsAccepted()));
        line(out, total);
    }

    private static void renderSectionOne(SectionOneAggregateView sectionOne, StringBuilder out) {
        line(out, List.of("Misura", "Categoria", "Persone"));
        for (SectionOneMeasureAggregateView measure : sectionOne.measures()) {
            for (SectionOneCategoryCountView category : measure.categoryTotals()) {
                line(out, Arrays.asList(measure.measureName(), category.categoryLabel(),
                        String.valueOf(category.peopleCount())));
            }
        }
    }

    private static void line(StringBuilder out, List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                out.append(';');
            }
            out.append(cell(cells.get(i)));
        }
        out.append(EOL);
    }

    private static String cell(String value) {
        if (value == null) {
            return "";
        }
        String neutralized = !value.isEmpty() && FORMULA_PREFIXES.indexOf(value.charAt(0)) >= 0
                ? "'" + value
                : value;
        if (neutralized.matches("(?s).*[;\"\n\r].*")) {
            return "\"" + neutralized.replace("\"", "\"\"") + "\"";
        }
        return neutralized;
    }

    private static String decimal(BigDecimal value) {
        if (value == null) {
            return "";
        }
        BigDecimal plain = value.scale() < 0 ? value.setScale(0) : value;
        return plain.toPlainString().replace('.', ',');
    }
}
