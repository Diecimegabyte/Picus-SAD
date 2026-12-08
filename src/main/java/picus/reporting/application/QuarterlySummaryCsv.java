package picus.reporting.application;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import picus.reporting.api.SectionOneAggregateView;
import picus.reporting.api.SectionOneCategoryCountView;
import picus.reporting.api.SectionOneMeasureAggregateView;
import picus.reporting.domain.RecipientCategory;

/**
 * Traduce il riepilogo trimestrale in CSV per il Banco (US-17): UTF-8 con BOM, separatore {@code ;}, fine riga
 * {@code \r\n}, decimali con la virgola. Le celle di testo sono neutralizzate contro la formula injection
 * (prefisso {@code '}) e quotate secondo RFC 4180, perché contengono nomi digitati dagli utenti. Le celle numeriche
 * non passano dalla neutralizzazione, così un valore negativo resta un numero.
 */
public final class QuarterlySummaryCsv {

    static final String BOM = "\uFEFF";
    private static final String EOL = "\r\n";
    private static final String FORMULA_PREFIXES = "=+-@\t\r";

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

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
        List<String> header = new ArrayList<>(Arrays.asList(text("Cognome"), text("Nome"), text("Codice fiscale"),
                text("Data di nascita"), text("Luogo di nascita"), text("Tipo operatore"),
                text("Tipo contratto"), text("Livello"), text("Costo orario lordo"), text("Ore lavorate"),
                text("Costo stimato"), text("Nuclei assistiti"), text("Beneficiari"), text("Accessi diretti")));
        for (RecipientCategory category : RecipientCategory.values()) {
            header.add(text(category.getLabel()));
        }
        line(out, header);

        for (OperatorSummaryRowView row : view.operators()) {
            List<String> cells = new ArrayList<>(Arrays.asList(text(row.lastName()), text(row.firstName()),
                    text(row.taxCode()), date(row.birthDate()), text(row.birthPlace()), text(row.operatorTypeLabel()), text(row.contractType()), text(row.contractLevel()),
                    decimal(row.hourlyGrossCost()), decimal(row.hoursWorked()), decimal(row.estimatedCost()),
                    String.valueOf(row.assistedHouseholds()), String.valueOf(row.totalBeneficiaries()),
                    String.valueOf(row.directAccesses())));
            for (RecipientCategory category : RecipientCategory.values()) {
                cells.add(String.valueOf(row.countsByCategory().getOrDefault(category.name(), 0)));
            }
            line(out, cells);
        }

        OperatorSummaryTotalsView totals = view.operatorTotals();
        List<String> total = new ArrayList<>(Arrays.asList(text("TOTALE"), "", "", "", "", "", "", "", "",
                decimal(totals.hoursWorked()), decimal(totals.estimatedCost()),
                String.valueOf(totals.assistedHouseholds()), String.valueOf(totals.totalBeneficiaries()),
                String.valueOf(totals.directAccesses())));
        for (RecipientCategory category : RecipientCategory.values()) {
            total.add(String.valueOf(totals.totalsByCategory().getOrDefault(category.name(), 0L)));
        }
        line(out, total);
    }

    private static void renderOpts(QuarterlySummaryView view, StringBuilder out) {
        List<String> header = new ArrayList<>(List.of(text("OPT"), text("Dati quantitativi inviati")));
        for (RecipientCategory category : RecipientCategory.values()) {
            header.add(text(category.getLabel()));
        }
        header.addAll(List.of(text("Subtotale dichiarato Donne + Uomini"), text("Richieste fatte"),
                text("Richieste accettate dall'erogatore")));
        line(out, header);

        for (OptSummaryRowView row : view.opts()) {
            List<String> cells = new ArrayList<>(Arrays.asList(text(row.optName()),
                    text(row.sectionOneSubmitted() ? "Sì" : "No")));
            for (RecipientCategory category : RecipientCategory.values()) {
                cells.add(String.valueOf(row.assistedByCategory().getOrDefault(category.name(), 0L)));
            }
            cells.add(String.valueOf(row.assistedTotal()));
            cells.add(String.valueOf(row.requestsCreated()));
            cells.add(String.valueOf(row.requestsAccepted()));
            line(out, cells);
        }

        List<String> total = new ArrayList<>(Arrays.asList(text("TOTALE"), ""));
        for (RecipientCategory category : RecipientCategory.values()) {
            total.add(String.valueOf(view.optAssistedByCategoryTotals().getOrDefault(category.name(), 0L)));
        }
        total.add(String.valueOf(view.optAssistedTotal()));
        total.add(String.valueOf(view.totalRequestsCreated()));
        total.add(String.valueOf(view.totalRequestsAccepted()));
        line(out, total);
    }

    private static void renderSectionOne(SectionOneAggregateView sectionOne, StringBuilder out) {
        line(out, Arrays.asList(text("Misura"), text("Categoria"), text("Persone")));
        for (SectionOneMeasureAggregateView measure : sectionOne.measures()) {
            for (SectionOneCategoryCountView category : measure.categoryTotals()) {
                line(out, Arrays.asList(text(measure.measureName()), text(category.categoryLabel()),
                        String.valueOf(category.peopleCount())));
            }
        }
    }

    /** Scrive una riga con celle già codificate, separate da {@code ;}. */
    static void line(StringBuilder out, List<String> encodedCells) {
        out.append(String.join(";", encodedCells)).append(EOL);
    }

    static String text(String value) {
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

    static String date(LocalDate value) {
        return value == null ? "" : DATE.format(value);
    }

    static String decimal(BigDecimal value) {
        if (value == null) {
            return "";
        }
        BigDecimal plain = value.scale() < 0 ? value.setScale(0) : value;
        return plain.toPlainString().replace('.', ',');
    }
}
