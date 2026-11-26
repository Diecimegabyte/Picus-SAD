package picus.reporting.web;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.reporting.application.SaveSectionOneCommand;
import picus.reporting.application.SectionOneDisplayStatus;
import picus.reporting.application.SectionOneReportView;
import picus.reporting.application.SectionOneService;
import picus.reporting.application.SubmitSectionOneResult;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;
import picus.reporting.domain.SectionOneEntry;

/**
 * Area di rendicontazione Sezione 1 per gli Operatori OPT (US-21, ADR-011).
 *
 * <p>Consente compilazione in bozza e invio definitivo al Banco con isolamento rigoroso
 * per l'organizzazione dell'utente autenticato.
 */
@Controller
@RequestMapping("/opt/reporting/section-one")
@PreAuthorize("hasRole('OPERATORE_OPT')")
@RequiredArgsConstructor
public class OptSectionOneController {

    private static final String VIEW = "reporting/opt-section-one";
    private static final String COUNT_PREFIX = "count_";
    private static final int RECENT_QUARTER_COUNT = 6;

    private final SectionOneService sectionOneService;

    /**
     * Mostra il prospetto di Sezione 1 per il trimestre selezionato e lo storico delle consegne dell'OPT.
     *
     * @param quarter codice trimestre facoltativo ({@code YYYY-Q#}), predefinito il trimestre corrente
     * @param model modello della vista
     * @return vista del prospetto OPT
     */
    @GetMapping
    public String view(
            @RequestParam(required = false) String quarter,
            Model model) {
        ReportingQuarter selectedQuarter = parseQuarterOr400(quarter);
        SectionOneReportView report = sectionOneService.loadForCurrentOpt(selectedQuarter);
        populateModel(model, selectedQuarter, report, Map.of(), List.of());
        return VIEW;
    }

    /**
     * Salva o aggiorna la bozza di Sezione 1 dell'OPT per il trimestre selezionato.
     *
     * @param quarter codice del trimestre
     * @param allParams parametri del form con prefisso {@code count_}
     * @param model modello della vista in caso di errore
     * @param redirectAttributes attributi flash per il redirect PRG
     * @return redirect al trimestre oppure la stessa vista con gli errori
     */
    @PostMapping("/draft")
    public String saveDraft(
            @RequestParam String quarter,
            @RequestParam Map<String, String> allParams,
            Model model,
            RedirectAttributes redirectAttributes) {
        return handleSaveOrSubmit(quarter, allParams, false, model, redirectAttributes);
    }

    /**
     * Conferma e invia definitivamente i conteggi di Sezione 1 al Banco.
     *
     * @param quarter codice del trimestre
     * @param allParams parametri del form con prefisso {@code count_}
     * @param model modello della vista in caso di errore
     * @param redirectAttributes attributi flash per il redirect PRG
     * @return redirect al trimestre oppure la stessa vista con gli errori
     */
    @PostMapping("/submit")
    public String submit(
            @RequestParam String quarter,
            @RequestParam Map<String, String> allParams,
            Model model,
            RedirectAttributes redirectAttributes) {
        return handleSaveOrSubmit(quarter, allParams, true, model, redirectAttributes);
    }

    private String handleSaveOrSubmit(
            String quarterCode,
            Map<String, String> allParams,
            boolean submitAction,
            Model model,
            RedirectAttributes redirectAttributes) {
        ReportingQuarter selectedQuarter = parseQuarterOr400(quarterCode);
        Map<String, String> rawValues = new LinkedHashMap<>();
        Set<String> errors = new LinkedHashSet<>();
        Map<UUID, Map<SectionOneCategory, Integer>> counts = parseCounts(allParams, rawValues, errors);

        if (!errors.isEmpty()) {
            SectionOneReportView report = sectionOneService.loadForCurrentOpt(selectedQuarter);
            populateModel(model, selectedQuarter, report, rawValues, List.copyOf(errors));
            return VIEW;
        }

        SaveSectionOneCommand command = new SaveSectionOneCommand(selectedQuarter, counts);
        try {
            if (submitAction) {
                SubmitSectionOneResult result = sectionOneService.submitForCurrentOpt(command);
                String message = result.newlySubmitted()
                        ? "Dati di Sezione 1 per " + selectedQuarter.label() + " inviati al Banco."
                        : "Dati di Sezione 1 per " + selectedQuarter.label() + " già inviati.";
                redirectAttributes.addFlashAttribute("success", message);
            } else {
                sectionOneService.saveDraftForCurrentOpt(command);
                redirectAttributes.addFlashAttribute(
                        "success", "Bozza di Sezione 1 per " + selectedQuarter.label() + " salvata.");
            }
            return "redirect:/opt/reporting/section-one?quarter=" + selectedQuarter.code();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            SectionOneReportView report = sectionOneService.loadForCurrentOpt(selectedQuarter);
            populateModel(model, selectedQuarter, report, rawValues, List.of(ex.getMessage()));
            return VIEW;
        } catch (OptimisticLockingFailureException | DataIntegrityViolationException ex) {
            SectionOneReportView report = sectionOneService.loadForCurrentOpt(selectedQuarter);
            if (submitAction && report.status() == SectionOneDisplayStatus.SUBMITTED) {
                if (matchesSavedCounts(counts, report)) {
                    redirectAttributes.addFlashAttribute(
                            "success", "Dati di Sezione 1 per " + selectedQuarter.label() + " già inviati.");
                    return "redirect:/opt/reporting/section-one?quarter=" + selectedQuarter.code();
                }
                populateModel(model, selectedQuarter, report, rawValues, List.of(
                        "La consegna di Sezione 1 per " + selectedQuarter.label()
                                + " è già stata inviata e non può essere modificata. "
                                + "I nuovi conteggi non sono stati salvati."));
                return VIEW;
            }
            populateModel(model, selectedQuarter, report, rawValues,
                    List.of("Aggiornamento simultaneo rilevato. Verifica i dati e riprova."));
            return VIEW;
        }
    }

    private static boolean matchesSavedCounts(
            Map<UUID, Map<SectionOneCategory, Integer>> submitted,
            SectionOneReportView report) {
        Map<UUID, Map<SectionOneCategory, Long>> savedByMeasure = new HashMap<>();
        for (var row : report.rows()) {
            Map<SectionOneCategory, Long> positive = new EnumMap<>(SectionOneCategory.class);
            row.countsByCategory().forEach((cat, val) -> {
                if (val != null && val > 0L) {
                    positive.put(cat, val);
                }
            });
            if (!positive.isEmpty()) {
                savedByMeasure.put(row.measureId(), positive);
            }
        }
        Map<UUID, Map<SectionOneCategory, Long>> submittedPositive = new HashMap<>();
        submitted.forEach((measureId, cats) -> {
            Map<SectionOneCategory, Long> positive = new EnumMap<>(SectionOneCategory.class);
            cats.forEach((cat, val) -> {
                if (val != null && val > 0) {
                    positive.put(cat, val.longValue());
                }
            });
            if (!positive.isEmpty()) {
                submittedPositive.put(measureId, positive);
            }
        });
        return savedByMeasure.equals(submittedPositive);
    }

    private static Map<UUID, Map<SectionOneCategory, Integer>> parseCounts(
            Map<String, String> allParams,
            Map<String, String> rawValues,
            Set<String> errors) {
        Map<UUID, Map<SectionOneCategory, Integer>> counts = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : allParams.entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith(COUNT_PREFIX)) {
                continue;
            }
            String rest = key.substring(COUNT_PREFIX.length());
            int separator = rest.indexOf('_');
            if (separator <= 0 || separator >= rest.length() - 1) {
                errors.add("Parametro di conteggio non riconosciuto.");
                continue;
            }
            UUID measureId;
            SectionOneCategory category;
            try {
                measureId = UUID.fromString(rest.substring(0, separator));
                category = SectionOneCategory.valueOf(rest.substring(separator + 1));
            } catch (IllegalArgumentException ex) {
                errors.add("Misura o categoria non valida nei dati inviati.");
                continue;
            }

            String rawValue = entry.getValue() == null ? "" : entry.getValue().trim();
            rawValues.put(key, rawValue);
            if (rawValue.isEmpty()) {
                continue;
            }
            try {
                int parsed = Integer.parseInt(rawValue);
                if (parsed < 0 || parsed > SectionOneEntry.MAX_COUNT) {
                    errors.add("Ogni conteggio deve essere compreso tra 0 e " + SectionOneEntry.MAX_COUNT + ".");
                } else {
                    counts.computeIfAbsent(measureId, ignored -> new EnumMap<>(SectionOneCategory.class))
                            .put(category, parsed);
                }
            } catch (NumberFormatException ex) {
                errors.add("Inserisci solo numeri interi validi nei conteggi.");
            }
        }
        return counts;
    }

    private static void populateModel(
            Model model,
            ReportingQuarter selectedQuarter,
            SectionOneReportView report,
            Map<String, String> rawValues,
            List<String> errors) {
        List<ReportingQuarter> quarters = new ArrayList<>(
                ReportingQuarter.recentQuarters(ReportingQuarter.current(), RECENT_QUARTER_COUNT));
        if (!quarters.contains(selectedQuarter)) {
            quarters.add(selectedQuarter);
            quarters.sort((a, b) -> b.compareTo(a));
        }
        model.addAttribute("report", report);
        model.addAttribute("categories", SectionOneCategory.values());
        model.addAttribute("quarters", List.copyOf(quarters));
        model.addAttribute("selectedQuarter", selectedQuarter.code());
        model.addAttribute("rawValues", rawValues);
        model.addAttribute("errors", errors);
    }

    static ReportingQuarter parseQuarterOr400(String quarter) {
        if (quarter == null || quarter.isBlank()) {
            return ReportingQuarter.current();
        }
        try {
            return ReportingQuarter.parse(quarter);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trimestre non valido.");
        }
    }
}
