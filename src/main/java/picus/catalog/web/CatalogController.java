package picus.catalog.web;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.catalog.application.CatalogManagementService;
import picus.catalog.application.DuplicateMeasureNameException;
import picus.catalog.application.MeasureManagementView;
import picus.catalog.application.MeasureNotFoundException;

/**
 * Pagine del Banco per gestire il catalogo delle misure (US-04). L'accesso è limitato al Banco
 * sia dalla configurazione di sicurezza ({@code /banco/**}) sia dal servizio applicativo.
 */
@Controller
public class CatalogController {

    private final CatalogManagementService catalogManagementService;

    public CatalogController(CatalogManagementService catalogManagementService) {
        this.catalogManagementService = catalogManagementService;
    }

    @GetMapping("/banco/catalog")
    String catalog(Model model) {
        model.addAttribute("measures", catalogManagementService.managementMeasures());
        return "catalog/index";
    }

    @GetMapping("/banco/catalog/new")
    String newMeasure(Model model) {
        prepareForm(model, new MeasureForm(), true, "/banco/catalog");
        return "catalog/measure-form";
    }

    @PostMapping("/banco/catalog")
    String createMeasure(
            @Valid @ModelAttribute("measureForm") MeasureForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            prepareForm(model, form, true, "/banco/catalog");
            return "catalog/measure-form";
        }

        try {
            catalogManagementService.createMeasure(form.getName(), form.getDescription(), form.getTypology());
        } catch (DuplicateMeasureNameException exception) {
            bindingResult.rejectValue("name", "duplicate", exception.getMessage());
            prepareForm(model, form, true, "/banco/catalog");
            return "catalog/measure-form";
        }

        redirectAttributes.addFlashAttribute("success", "Misura aggiunta al catalogo.");
        return "redirect:/banco/catalog";
    }

    @GetMapping("/banco/catalog/{measureId}/edit")
    String editMeasure(@PathVariable UUID measureId, Model model) {
        MeasureManagementView measure = catalogManagementService.findForManagement(measureId);
        MeasureForm form = new MeasureForm();
        form.setName(measure.name());
        form.setDescription(measure.description());
        form.setTypology(measure.typology());
        prepareForm(model, form, false, "/banco/catalog/" + measureId);
        model.addAttribute("measureName", measure.name());
        return "catalog/measure-form";
    }

    @PostMapping("/banco/catalog/{measureId}")
    String updateMeasure(
            @PathVariable UUID measureId,
            @Valid @ModelAttribute("measureForm") MeasureForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            MeasureManagementView measure = catalogManagementService.findForManagement(measureId);
            prepareForm(model, form, false, "/banco/catalog/" + measureId);
            model.addAttribute("measureName", measure.name());
            return "catalog/measure-form";
        }

        catalogManagementService.updateMeasure(
            measureId, form.getDescription(), form.getTypology());
        redirectAttributes.addFlashAttribute("success", "Misura aggiornata.");
        return "redirect:/banco/catalog";
    }

    @PostMapping("/banco/catalog/{measureId}/deactivate")
    String deactivateMeasure(
            @PathVariable UUID measureId,
            RedirectAttributes redirectAttributes) {
        catalogManagementService.deactivateMeasure(measureId);
        redirectAttributes.addFlashAttribute("success", "Misura disattivata.");
        return "redirect:/banco/catalog";
    }

    @PostMapping("/banco/catalog/{measureId}/reactivate")
    String reactivateMeasure(
            @PathVariable UUID measureId,
            RedirectAttributes redirectAttributes) {
        catalogManagementService.reactivateMeasure(measureId);
        redirectAttributes.addFlashAttribute("success", "Misura riattivata.");
        return "redirect:/banco/catalog";
    }

    @ExceptionHandler(MeasureNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    String measureNotFound() {
        return "catalog/not-found";
    }

    private static void prepareForm(Model model, MeasureForm form, boolean isNew, String formAction) {
        model.addAttribute("measureForm", form);
        model.addAttribute("isNew", isNew);
        model.addAttribute("formAction", formAction);
    }
}
