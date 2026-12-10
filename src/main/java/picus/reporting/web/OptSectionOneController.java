package picus.reporting.web;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.reporting.application.SaveSectionOneCommand;
import picus.reporting.application.SectionOneReportView;
import picus.reporting.application.SectionOneService;
import picus.reporting.application.SubmitSectionOneResult;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.RecipientCategory;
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

    private final SectionOneService sectionOneService;

    /**
     * Mostra il prospetto di Sezione 1 per il trimestre selezionato e lo storico delle consegne dell'OPT.
     *
     * @param quarter codice trimestre facoltativo ({@code YYYY-Q#}), predefinito il trimestre corrente
     * @param anno anno scelto nel selettore, facoltativo (con {@code trimestre} prevale su {@code quarter})
     * @param trimestre trimestre da 1 a 4 scelto nel selettore, facoltativo
     * @param model modello della vista
     * @return vista del prospetto OPT
     */
    @GetMapping
    public String view(
            @RequestParam(required = false) String quarter,
            @RequestParam(required = false) Integer anno, @RequestParam(required = false) Integer trimestre,
            Model model) {
        ReportingQuarter currentQuarter = sectionOneService.currentQuarter();
        ReportingQuarter selectedQuarter = ReportingQuarterSupport.parseQuarterOr400(quarter, anno, trimestre, currentQuarter);
        SectionOneReportView report = sectionOneService.loadForCurrentOpt(selectedQuarter);
        populateModel(model, currentQuarter, selectedQuarter, report, Map.of(), List.of());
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
        ReportingQuarter currentQuarter = sectionOneService.currentQuarter();
        ReportingQuarter selectedQuarter = ReportingQuarterSupport.parseQuarterOr400(quarterCode, currentQuarter);
        Map<String, String> rawValues = new LinkedHashMap<>();
        Set<String> errors = new LinkedHashSet<>();
        Map<UUID, Map<RecipientCategory, Integer>> counts = parseCounts(allParams, rawValues, errors);

        if (!errors.isEmpty()) {
            SectionOneReportView report = sectionOneService.loadForCurrentOpt(selectedQuarter);
            populateModel(model, currentQuarter, selectedQuarter, report, rawValues, List.copyOf(errors));
            return VIEW;
        }

        SaveSectionOneCommand command = new SaveSectionOneCommand(selectedQuarter, counts);
        try {
            if (submitAction) {
                SubmitSectionOneResult result = sectionOneService.submitForCurrentOpt(command);
                String message = result.newlySubmitted()
                        ? "Dati quantitativi del " + selectedQuarter.label() + " inviati al Banco."
                        : "Dati quantitativi del " + selectedQuarter.label() + " già inviati.";
                redirectAttributes.addFlashAttribute("success", message);
            } else {
                sectionOneService.saveDraftForCurrentOpt(command);
                redirectAttributes.addFlashAttribute(
                        "success", "Bozza dei dati quantitativi del " + selectedQuarter.label() + " salvata.");
            }
            return "redirect:/opt/reporting/section-one?quarter=" + selectedQuarter.code();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            // Comprende i conflitti con un salvataggio concorrente: l'esito e il messaggio li decide il servizio (#213).
            SectionOneReportView report = sectionOneService.loadForCurrentOpt(selectedQuarter);
            populateModel(model, currentQuarter, selectedQuarter, report, rawValues, List.of(ex.getMessage()));
            return VIEW;
        }
    }

    private static Map<UUID, Map<RecipientCategory, Integer>> parseCounts(
            Map<String, String> allParams,
            Map<String, String> rawValues,
            Set<String> errors) {
        Map<UUID, Map<RecipientCategory, Integer>> counts = new LinkedHashMap<>();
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
            RecipientCategory category;
            try {
                measureId = UUID.fromString(rest.substring(0, separator));
                category = RecipientCategory.valueOf(rest.substring(separator + 1));
            } catch (IllegalArgumentException ex) {
                errors.add("Misura o categoria non valida nei dati inviati.");
                continue;
            }

            String rawValue = entry.getValue() == null ? "" : entry.getValue().trim();
            rawValues.put(key, rawValue);
            if (rawValue.isEmpty()) {
                continue;
            }
            // Come il browser con step="1": anche 5.0 e 1e3 sono interi (#264).
            Optional<Integer> parsed = HtmlNumberInput.parseWhole(rawValue);
            if (parsed.isEmpty()) {
                errors.add("Inserisci solo numeri interi validi nei conteggi.");
            } else if (parsed.get() < 0 || parsed.get() > SectionOneEntry.MAX_COUNT) {
                errors.add("Ogni conteggio deve essere compreso tra 0 e " + SectionOneEntry.MAX_COUNT + ".");
            } else {
                counts.computeIfAbsent(measureId, ignored -> new EnumMap<>(RecipientCategory.class))
                        .put(category, parsed.get());
            }
        }
        return counts;
    }

    private static void populateModel(
            Model model,
            ReportingQuarter currentQuarter,
            ReportingQuarter selectedQuarter,
            SectionOneReportView report,
            Map<String, String> rawValues,
            List<String> errors) {
        model.addAttribute("report", report);
        model.addAttribute("categories", RecipientCategory.values());
        ReportingQuarterSupport.addQuarterPicker(model, selectedQuarter, currentQuarter);
        model.addAttribute("rawValues", rawValues);
        model.addAttribute("errors", errors);
    }
}
