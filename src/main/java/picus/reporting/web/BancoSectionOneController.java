package picus.reporting.web;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import picus.reporting.application.SectionOneBancoOverview;
import picus.reporting.application.SectionOneService;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;

/**
 * Consultazione aggregata dei dati trimestrali di Sezione 1 delle OPT per il Banco (US-21, ADR-011).
 */
@Controller
@RequestMapping("/banco/reporting/section-one")
@PreAuthorize("hasRole('OPERATORE_BANCO')")
@RequiredArgsConstructor
public class BancoSectionOneController {

    private final SectionOneService sectionOneService;

    /**
     * Mostra i totali aggregati delle consegne inviate nel trimestre scelto e lo stato di ciascuna OPT.
     *
     * @param quarter codice trimestre facoltativo ({@code YYYY-Q#}), predefinito il trimestre corrente
     * @param anno anno scelto nel selettore, facoltativo (con {@code trimestre} prevale su {@code quarter})
     * @param trimestre trimestre da 1 a 4 scelto nel selettore, facoltativo
     * @param model modello della vista
     * @return vista del riepilogo Banco
     */
    @GetMapping
    public String overview(
            @RequestParam(required = false) String quarter,
            @RequestParam(required = false) Integer anno, @RequestParam(required = false) Integer trimestre,
            Model model) {
        ReportingQuarter currentQuarter = sectionOneService.currentQuarter();
        ReportingQuarter selectedQuarter = ReportingQuarterSupport.parseQuarterOr400(quarter, anno, trimestre, currentQuarter);
        SectionOneBancoOverview overview = sectionOneService.overviewForBanco(selectedQuarter);

        model.addAttribute("overview", overview);
        model.addAttribute("categories", SectionOneCategory.values());
        ReportingQuarterSupport.addQuarterPicker(model, selectedQuarter, currentQuarter);
        return "reporting/banco-section-one";
    }
}
