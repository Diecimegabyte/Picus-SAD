package picus.providers.web;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import picus.providers.application.OfferedMeasureService;

/** Consultazione delle dichiarazioni US-05, senza operazioni di modifica Banco. */
@Controller
@RequiredArgsConstructor
public class BancoOfferedMeasureController {
    private final OfferedMeasureService offeredMeasures;

    public record OfferedMeasureDisplay(String organizationName, String measureName, List<String> slots) {}

    @GetMapping("/banco/offered-measures")
    String list(Model model) {
        model.addAttribute("offeredMeasures", offeredMeasures.listForBanco().stream().map(offered ->
            new OfferedMeasureDisplay(offered.organizationName(), offered.measureName(), offered.slots().stream()
                .map(slot -> DeclareOfferedMeasureForm.formatDay(slot.dayOfWeek()) + " — "
                    + ("MATTINA".equals(slot.timeSlot()) ? "Mattina" : "Pomeriggio"))
                .toList())).toList());
        return "providers/banco-offered-measures";
    }
}
