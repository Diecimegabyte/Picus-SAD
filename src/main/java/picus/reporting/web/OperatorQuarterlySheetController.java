package picus.reporting.web;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.reporting.application.OperatorQuarterlySheetService;
import picus.reporting.application.OperatorQuarterlySheetView;
import picus.reporting.application.SaveOperatorQuarterlySheetCommand;
import picus.reporting.application.SectionOneDisplayStatus;
import picus.reporting.application.SubmitOperatorQuarterlySheetResult;
import picus.reporting.domain.OperatorContractLevel;
import picus.reporting.domain.OperatorContractType;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;
import picus.reporting.domain.ServiceNetworkNode;

/**
 * Area di compilazione e invio della scheda di monitoraggio trimestrale per gli Operatori pagati dal Banco
 * (US-15, US-16, ADR-011).
 */
@Controller
@RequestMapping("/operatore/reporting/sheet")
@PreAuthorize("hasRole('OPERATORE_PAGATO_DAL_BANCO')")
@RequiredArgsConstructor
public class OperatorQuarterlySheetController {

    private static final String VIEW = "reporting/operatore-quarterly-sheet";

    private final OperatorQuarterlySheetService sheetService;

    /**
     * Mostra la scheda trimestrale dell'operatore autenticato per il trimestre scelto e il suo storico.
     *
     * @param quarter codice trimestre facoltativo ({@code YYYY-Q#}), predefinito il trimestre corrente
     * @param anno anno scelto nel selettore, facoltativo (con {@code trimestre} prevale su {@code quarter})
     * @param trimestre trimestre da 1 a 4 scelto nel selettore, facoltativo
     * @param model modello della vista
     * @return vista della scheda trimestrale
     */
    @GetMapping
    public String view(@RequestParam(required = false) String quarter,
                       @RequestParam(required = false) Integer anno, @RequestParam(required = false) Integer trimestre, Model model) {
        ReportingQuarter currentQuarter = sheetService.currentQuarter();
        ReportingQuarter selectedQuarter = ReportingQuarterSupport.parseQuarterOr400(quarter, anno, trimestre, currentQuarter);
        OperatorQuarterlySheetView sheet = sheetService.loadForCurrentOperator(selectedQuarter);
        populateModel(model, currentQuarter, selectedQuarter, sheet,
                OperatorQuarterlySheetFormState.fromContent(sheet.content()), List.of());
        return VIEW;
    }

    /**
     * Salva o aggiorna la bozza privata della scheda trimestrale per l'operatore autenticato.
     *
     * @param quarter codice del trimestre
     * @param allParams parametri del form
     * @param model modello della vista in caso di errore
     * @param redirectAttributes attributi flash per il redirect PRG
     * @return redirect al trimestre oppure vista con errori
     */
    @PostMapping("/draft")
    public String saveDraft(
            @RequestParam String quarter,
            @RequestParam MultiValueMap<String, String> allParams,
            Model model,
            RedirectAttributes redirectAttributes) {
        return handleSaveOrSubmit(quarter, allParams, false, model, redirectAttributes);
    }

    /**
     * Firma e invia definitivamente la scheda trimestrale al Banco.
     *
     * @param quarter codice del trimestre
     * @param allParams parametri del form
     * @param model modello della vista in caso di errore
     * @param redirectAttributes attributi flash per il redirect PRG
     * @return redirect al trimestre oppure vista con errori
     */
    @PostMapping("/submit")
    public String submit(
            @RequestParam String quarter,
            @RequestParam MultiValueMap<String, String> allParams,
            Model model,
            RedirectAttributes redirectAttributes) {
        return handleSaveOrSubmit(quarter, allParams, true, model, redirectAttributes);
    }

    private String handleSaveOrSubmit(
            String quarterCode,
            MultiValueMap<String, String> allParams,
            boolean submitAction,
            Model model,
            RedirectAttributes redirectAttributes) {
        ReportingQuarter currentQuarter = sheetService.currentQuarter();
        ReportingQuarter selectedQuarter = ReportingQuarterSupport.parseQuarterOr400(quarterCode, currentQuarter);
        OperatorQuarterlySheetFormState.ParseResult parsed = OperatorQuarterlySheetFormState.parse(allParams);

        if (!parsed.errors().isEmpty()) {
            OperatorQuarterlySheetView sheet = sheetService.loadForCurrentOperator(selectedQuarter);
            populateModel(model, currentQuarter, selectedQuarter, sheet, parsed.form(), parsed.errors());
            return VIEW;
        }

        SaveOperatorQuarterlySheetCommand command =
                new SaveOperatorQuarterlySheetCommand(selectedQuarter, parsed.content());
        try {
            if (submitAction) {
                SubmitOperatorQuarterlySheetResult result = sheetService.submitForCurrentOperator(command);
                String message = result.newlySubmitted()
                        ? (result.submittedLate()
                                ? "Scheda trimestrale per " + selectedQuarter.label()
                                        + " firmata e inviata al Banco (oltre la scadenza indicativa)."
                                : "Scheda trimestrale per " + selectedQuarter.label()
                                        + " firmata e inviata al Banco.")
                        : "Scheda trimestrale per " + selectedQuarter.label() + " già inviata.";
                redirectAttributes.addFlashAttribute("success", message);
            } else {
                sheetService.saveDraftForCurrentOperator(command);
                redirectAttributes.addFlashAttribute(
                        "success", "Bozza della scheda trimestrale per " + selectedQuarter.label() + " salvata.");
            }
            return "redirect:/operatore/reporting/sheet?quarter=" + selectedQuarter.code();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            OperatorQuarterlySheetView sheet = sheetService.loadForCurrentOperator(selectedQuarter);
            populateModel(model, currentQuarter, selectedQuarter, sheet, parsed.form(), List.of(ex.getMessage()));
            return VIEW;
        } catch (OptimisticLockingFailureException | DataIntegrityViolationException ex) {
            OperatorQuarterlySheetView sheet = sheetService.loadForCurrentOperator(selectedQuarter);
            if (submitAction && sheet.status() == SectionOneDisplayStatus.SUBMITTED) {
                if (sheet.matchesContent(parsed.content())) {
                    redirectAttributes.addFlashAttribute(
                            "success", "Scheda trimestrale per " + selectedQuarter.label() + " già inviata.");
                    return "redirect:/operatore/reporting/sheet?quarter=" + selectedQuarter.code();
                }
                populateModel(model, currentQuarter, selectedQuarter, sheet, parsed.form(), List.of(
                        "La scheda trimestrale per " + selectedQuarter.label()
                                + " è già stata inviata e non può essere modificata. "
                                + "I nuovi dati non sono stati salvati."));
                return VIEW;
            }
            populateModel(model, currentQuarter, selectedQuarter, sheet, parsed.form(),
                    List.of("Aggiornamento simultaneo rilevato. Verifica i dati e riprova."));
            return VIEW;
        }
    }

    private static void populateModel(
            Model model,
            ReportingQuarter currentQuarter,
            ReportingQuarter selectedQuarter,
            OperatorQuarterlySheetView sheet,
            OperatorQuarterlySheetFormState form,
            List<String> errors) {
        model.addAttribute("sheet", sheet);
        model.addAttribute("form", form);
        model.addAttribute("employmentTypes", OperatorEmploymentType.values());
        model.addAttribute("contractTypes", OperatorContractType.values());
        model.addAttribute("contractLevels", OperatorContractLevel.values());
        model.addAttribute("categories", SectionOneCategory.values());
        model.addAttribute("networkNodes", ServiceNetworkNode.values());
        ReportingQuarterSupport.addQuarterPicker(model, selectedQuarter, currentQuarter);
        model.addAttribute("errors", errors);
    }
}
