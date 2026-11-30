package picus.reporting.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.reporting.application.OperatorQuarterlySheetService;
import picus.reporting.application.OperatorQuarterlySheetView;
import picus.reporting.application.SaveOperatorQuarterlySheetCommand;
import picus.reporting.application.SubmitOperatorQuarterlySheetResult;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;
import picus.reporting.domain.ServiceNetworkNode;

import java.beans.PropertyEditorSupport;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/operatore/reporting/sheet")
@PreAuthorize("hasRole('OPERATORE_PAGATO_DAL_BANCO')")
@RequiredArgsConstructor
public class OperatorQuarterlySheetController {

    private final OperatorQuarterlySheetService sheetService;

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(LocalDate.class, new PropertyEditorSupport() {
            @Override
            public void setAsText(String text) throws IllegalArgumentException {
                if (text == null || text.isBlank()) {
                    setValue(null);
                    return;
                }
                try {
                    setValue(LocalDate.parse(text.trim(), DateTimeFormatter.ISO_LOCAL_DATE));
                } catch (DateTimeParseException ex) {
                    throw new IllegalArgumentException("Inserisci una data di nascita valida.");
                }
            }
        });

        binder.registerCustomEditor(BigDecimal.class, new PropertyEditorSupport() {
            @Override
            public void setAsText(String text) throws IllegalArgumentException {
                if (text == null || text.isBlank()) {
                    setValue(null);
                    return;
                }
                String trimmed = text.trim();
                if (trimmed.length() > 20 || !trimmed.matches("[+-]?\\d+(\\.\\d+)?")) {
                    throw new IllegalArgumentException("Inserisci un numero valido.");
                }
                try {
                    setValue(new BigDecimal(trimmed));
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Inserisci un numero valido.");
                }
            }
        });
    }

    @GetMapping
    public String showForm(
            @RequestParam(name = "quarter", required = false) String rawQuarter,
            Model model
    ) {
        ReportingQuarter currentQuarter = ReportingQuarter.current();
        ReportingQuarter quarter = ReportingQuarterSupport.parseQuarterOr400(rawQuarter, currentQuarter);

        OperatorQuarterlySheetView view = sheetService.loadForCurrentOperator(quarter);
        model.addAttribute("sheet", view);
        model.addAttribute("form", OperatorQuarterlySheetForm.fromView(view));
        populateModel(model, quarter, currentQuarter, null);
        return "reporting/operatore-quarterly-sheet";
    }

    @PostMapping("/draft")
    public String saveDraft(
            @Valid @ModelAttribute("form") OperatorQuarterlySheetForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        String rawQuarter = (form.getQuarterCode() != null && !form.getQuarterCode().isBlank())
                ? form.getQuarterCode()
                : form.getQuarter();
        ReportingQuarter currentQuarter = ReportingQuarter.current();
        ReportingQuarter quarter = ReportingQuarterSupport.parseQuarterOr400(rawQuarter, currentQuarter);

        form.setQuarter(quarter.code());
        form.setQuarterCode(quarter.code());

        if (bindingResult.hasErrors()) {
            model.addAttribute("sheet", sheetService.loadForCurrentOperator(quarter));
            populateModel(model, quarter, currentQuarter, bindingResult);
            return "reporting/operatore-quarterly-sheet";
        }

        try {
            SaveOperatorQuarterlySheetCommand command = form.toCommand();
            sheetService.saveDraft(command);
            redirectAttributes.addFlashAttribute("success", "Bozza salvata con successo.");
            return "redirect:/operatore/reporting/sheet?quarter=" + quarter.code();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            String message = ex.getMessage() != null ? ex.getMessage() : "Operazione non valida.";
            bindingResult.reject("error", message);
            model.addAttribute("error", message);
            model.addAttribute("sheet", sheetService.loadForCurrentOperator(quarter));
            populateModel(model, quarter, currentQuarter, bindingResult);
            return "reporting/operatore-quarterly-sheet";
        }
    }

    @PostMapping("/submit")
    public String submit(
            @Valid @ModelAttribute("form") OperatorQuarterlySheetForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        String rawQuarter = (form.getQuarterCode() != null && !form.getQuarterCode().isBlank())
                ? form.getQuarterCode()
                : form.getQuarter();
        ReportingQuarter currentQuarter = ReportingQuarter.current();
        ReportingQuarter quarter = ReportingQuarterSupport.parseQuarterOr400(rawQuarter, currentQuarter);

        form.setQuarter(quarter.code());
        form.setQuarterCode(quarter.code());

        if (bindingResult.hasErrors()) {
            model.addAttribute("sheet", sheetService.loadForCurrentOperator(quarter));
            populateModel(model, quarter, currentQuarter, bindingResult);
            return "reporting/operatore-quarterly-sheet";
        }

        try {
            SaveOperatorQuarterlySheetCommand command = form.toCommand();
            SubmitOperatorQuarterlySheetResult result = sheetService.submit(command);

            if (result.newlySubmitted()) {
                redirectAttributes.addFlashAttribute("success", "Scheda trimestrale firmata e inviata al Banco con successo.");
            } else {
                redirectAttributes.addFlashAttribute("success", "La scheda trimestrale per questo trimestre è già inviata.");
            }
            return "redirect:/operatore/reporting/sheet?quarter=" + quarter.code();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            String message = ex.getMessage() != null ? ex.getMessage() : "Operazione non valida.";
            bindingResult.reject("error", message);
            model.addAttribute("error", message);
            model.addAttribute("sheet", sheetService.loadForCurrentOperator(quarter));
            populateModel(model, quarter, currentQuarter, bindingResult);
            return "reporting/operatore-quarterly-sheet";
        }
    }

    private void populateModel(
            Model model,
            ReportingQuarter quarter,
            ReportingQuarter currentQuarter,
            BindingResult bindingResult
    ) {
        model.addAttribute("quarters", ReportingQuarterSupport.selectableQuarters(quarter, currentQuarter));
        model.addAttribute("selectedQuarter", quarter.code());
        model.addAttribute("employmentTypes", OperatorEmploymentType.values());
        model.addAttribute("categories", SectionOneCategory.values());
        model.addAttribute("networkNodes", ServiceNetworkNode.values());
        model.addAttribute("errors", extractErrors(bindingResult));
    }

    private List<String> extractErrors(BindingResult bindingResult) {
        if (bindingResult == null || !bindingResult.hasErrors()) {
            return List.of();
        }
        List<String> messages = new ArrayList<>();
        for (ObjectError error : bindingResult.getAllErrors()) {
            if (error instanceof FieldError fieldError && "typeMismatch".equals(fieldError.getCode())) {
                messages.add(typeMismatchMessage(fieldError.getField()));
            } else if (error.getDefaultMessage() != null && !error.getDefaultMessage().isBlank()) {
                messages.add(error.getDefaultMessage());
            }
        }
        return messages;
    }

    private String typeMismatchMessage(String field) {
        return switch (field) {
            case "birthDate" -> "Inserisci una data di nascita valida.";
            case "hourlyGrossCost" -> "Inserisci un costo orario lordo: deve essere un numero valido.";
            case "hoursWorked" -> "Inserisci le ore prestate: devono essere un numero valido.";
            default -> "Inserisci un numero valido.";
        };
    }
}