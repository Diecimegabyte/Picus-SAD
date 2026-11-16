package picus.providers.web;

import jakarta.validation.Valid;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import picus.catalog.api.CatalogQueryService;
import picus.providers.api.OfferedMeasureView;
import picus.providers.api.WeeklySlotView;
import picus.providers.application.DeclareOfferedMeasureCommand;
import picus.providers.application.OfferedMeasureNotFoundException;
import picus.providers.application.OfferedMeasureService;
import picus.providers.domain.TimeSlot;

/**
 * Controller Web Spring MVC per la gestione delle misure erogate dalle OPT e della capacità (US-05).
 */
@Controller
@RequestMapping("/opt/measures")
@RequiredArgsConstructor
public class OfferedMeasureController {

    private final OfferedMeasureService offeredMeasureService;
    private final CatalogQueryService catalogQueryService;

    public record DayOption(DayOfWeek day, String name, String morningValue, String afternoonValue) {}

    public record SlotDisplay(String dayItalian, String timeSlotItalian) {}

    public record OfferedMeasureDisplay(UUID measureId, UUID organizationId, String measureName, List<SlotDisplay> slots) {}

    static List<DayOption> getDaysList() {
        return List.of(
            dayOption(DayOfWeek.MONDAY, "Lunedì"),
            dayOption(DayOfWeek.TUESDAY, "Martedì"),
            dayOption(DayOfWeek.WEDNESDAY, "Mercoledì"),
            dayOption(DayOfWeek.THURSDAY, "Giovedì"),
            dayOption(DayOfWeek.FRIDAY, "Venerdì"),
            dayOption(DayOfWeek.SATURDAY, "Sabato"),
            dayOption(DayOfWeek.SUNDAY, "Domenica")
        );
    }

    private static DayOption dayOption(DayOfWeek day, String name) {
        return new DayOption(day, name,
            DeclareOfferedMeasureForm.slotValue(day, TimeSlot.MATTINA.name()),
            DeclareOfferedMeasureForm.slotValue(day, TimeSlot.POMERIGGIO.name()));
    }

    /**
     * Mostra l'elenco delle misure erogate dall'OPT corrente.
     *
     * @param model modello della vista
     * @return la vista delle misure erogate
     */
    @GetMapping
    String list(Model model) {
        List<OfferedMeasureView> rawMeasures = offeredMeasureService.myOfferedMeasures();
        List<OfferedMeasureDisplay> offeredMeasures = rawMeasures.stream().map(om -> {
            List<SlotDisplay> slots = om.slots().stream().map(slot -> new SlotDisplay(
                DeclareOfferedMeasureForm.formatDay(slot.dayOfWeek()),
                DeclareOfferedMeasureForm.formatTimeSlot(slot.timeSlot())
            )).toList();
            return new OfferedMeasureDisplay(om.measureId(), om.organizationId(), om.measureName(), slots);
        }).toList();

        model.addAttribute("offeredMeasures", offeredMeasures);
        model.addAttribute("activeMeasures", catalogQueryService.activeMeasures());
        return "providers/offered-measures";
    }

    /**
     * Mostra il form per dichiarare una nuova misura o capacità.
     *
     * @param model modello della vista
     * @return la vista di dettaglio/form
     */
    @GetMapping("/new")
    String showNewForm(Model model) {
        model.addAttribute("form", new DeclareOfferedMeasureForm());
        model.addAttribute("activeMeasures", catalogQueryService.activeMeasures());
        model.addAttribute("days", getDaysList());
        return "providers/offered-measures-detail";
    }

    /**
     * Mostra il form per modificare una misura erogata esistente (AC 3).
     *
     * @param measureId identificativo della misura
     * @param model modello della vista
     * @return la vista di dettaglio/form precompilata
     */
    @GetMapping("/{measureId}/edit")
    String showEditForm(@PathVariable UUID measureId, Model model) {
        OfferedMeasureView om = offeredMeasureService.findMine(measureId)
            .orElseThrow(OfferedMeasureNotFoundException::new);
        List<String> slots = new ArrayList<>();
        if (om.slots() != null) {
            for (WeeklySlotView slot : om.slots()) {
                slots.add(DeclareOfferedMeasureForm.slotValue(slot.dayOfWeek(), slot.timeSlot()));
            }
        }
        DeclareOfferedMeasureForm form = new DeclareOfferedMeasureForm(om.measureId(), slots);

        addLockedMeasure(model, om);
        model.addAttribute("form", form);
        model.addAttribute("activeMeasures", catalogQueryService.activeMeasures());
        model.addAttribute("days", getDaysList());
        return "providers/offered-measures-detail";
    }

    /**
     * Dichiara o aggiorna la misura erogata e la capacità.
     *
     * @param form dati del form
     * @param result esito della validazione
     * @param model modello della vista in caso di errore
     * @return redirect all'elenco in caso di successo, altrimenti la vista del form
     */
    @PostMapping
    String declare(
            @Valid @ModelAttribute("form") DeclareOfferedMeasureForm form,
            BindingResult result,
            Model model) {
        if (result.hasErrors()) {
            addLockedMeasure(model, form.getMeasureId());
            model.addAttribute("activeMeasures", catalogQueryService.activeMeasures());
            model.addAttribute("days", getDaysList());
            return "providers/offered-measures-detail";
        }
        try {
            offeredMeasureService.declareOfferedMeasure(
                new DeclareOfferedMeasureCommand(form.getMeasureId(), form.toSlotSet())
            );
        } catch (IllegalArgumentException e) {
            result.reject("declaration", e.getMessage());
            addLockedMeasure(model, form.getMeasureId());
            model.addAttribute("activeMeasures", catalogQueryService.activeMeasures());
            model.addAttribute("days", getDaysList());
            return "providers/offered-measures-detail";
        }
        return "redirect:/opt/measures";
    }

    /** Una misura già dichiarata non si cambia nel form di modifica: si mostra il nome, senza selezione. */
    private void addLockedMeasure(Model model, UUID measureId) {
        if (measureId != null) {
            offeredMeasureService.findMine(measureId).ifPresent(om -> addLockedMeasure(model, om));
        }
    }

    private static void addLockedMeasure(Model model, OfferedMeasureView om) {
        model.addAttribute("editing", true);
        model.addAttribute("measureName", om.measureName());
    }

    @ExceptionHandler(OfferedMeasureNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    String notFound() {
        return "Misura erogata non trovata.";
    }

    /**
     * Rimuove una misura erogata.
     *
     * @param measureId identificativo della misura
     * @return redirect all'elenco
     */
    @PostMapping("/{measureId}/delete")
    String delete(@PathVariable UUID measureId) {
        offeredMeasureService.removeOfferedMeasure(measureId);
        return "redirect:/opt/measures";
    }
}
