package picus.reporting.web;

import java.util.List;
import java.util.stream.IntStream;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.server.ResponseStatusException;
import picus.reporting.domain.ReportingQuarter;

/**
 * Utilità condivisa dai controller di {@code reporting} per il parsing del trimestre e il selettore anno + trimestre.
 */
final class ReportingQuarterSupport {

    /** Primo anno del selettore: il programma è rendicontato in PICUS dal 2026, gli anni prima non hanno consegne. */
    static final int FIRST_SELECTABLE_YEAR = 2026;

    private ReportingQuarterSupport() {
    }

    /**
     * Legge il trimestre dalla coppia {@code anno} e {@code trimestre} del selettore oppure dal codice {@code quarter}
     * ({@code YYYY-Q#}) usato nei collegamenti; senza parametri restituisce il trimestre corrente.
     *
     * @param quarter codice del trimestre, facoltativo
     * @param year anno scelto nel selettore, facoltativo
     * @param quarterNumber trimestre da 1 a 4 scelto nel selettore, facoltativo
     * @param currentQuarter trimestre corrente
     * @return trimestre richiesto
     * @throws ResponseStatusException 400 se il trimestre non è valido
     */
    static ReportingQuarter parseQuarterOr400(
            String quarter, Integer year, Integer quarterNumber, ReportingQuarter currentQuarter) {
        try {
            if (year != null && quarterNumber != null) {
                return new ReportingQuarter(year, quarterNumber);
            }
            if (quarter == null || quarter.isBlank()) {
                return currentQuarter;
            }
            return ReportingQuarter.parse(quarter);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trimestre non valido.");
        }
    }

    static ReportingQuarter parseQuarterOr400(String quarter, ReportingQuarter currentQuarter) {
        return parseQuarterOr400(quarter, null, null, currentQuarter);
    }

    /**
     * Aggiunge al modello i dati del selettore: gli anni dal più recente a {@link #FIRST_SELECTABLE_YEAR} e il
     * trimestre scelto. Le voci crescono di una all'anno, quindi non serve paginare.
     *
     * @param model modello della vista
     * @param selectedQuarter trimestre mostrato
     * @param currentQuarter trimestre corrente
     */
    static void addQuarterPicker(Model model, ReportingQuarter selectedQuarter, ReportingQuarter currentQuarter) {
        model.addAttribute("quarterYears", selectableYears(selectedQuarter, currentQuarter));
        model.addAttribute("selectedYear", selectedQuarter.getReportYear());
        model.addAttribute("selectedQuarterNumber", selectedQuarter.getQuarterNumber());
        model.addAttribute("selectedQuarter", selectedQuarter.code());
    }

    /** Anni in ordine decrescente; include l'anno scelto anche se fuori dall'intervallo ordinario (link diretto). */
    static List<Integer> selectableYears(ReportingQuarter selectedQuarter, ReportingQuarter currentQuarter) {
        int newest = Math.max(currentQuarter.getReportYear(), selectedQuarter.getReportYear());
        int oldest = Math.min(FIRST_SELECTABLE_YEAR, selectedQuarter.getReportYear());
        return IntStream.iterate(newest, y -> y >= oldest, y -> y - 1).boxed().toList();
    }
}
