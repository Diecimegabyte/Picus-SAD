package picus.reporting.web;

import java.util.ArrayList;
import java.util.List;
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

    private static final int RECENT_QUARTER_COUNT = 6;

    private final SectionOneService sectionOneService;

    /**
     * Mostra i totali aggregati delle consegne inviate nel trimestre scelto e lo stato di ciascuna OPT.
     *
     * @param quarter codice trimestre facoltativo ({@code YYYY-Q#}), predefinito il trimestre corrente
     * @param model modello della vista
     * @return vista del riepilogo Banco
     */
    @GetMapping
    public String overview(
            @RequestParam(required = false) String quarter,
            Model model) {
        ReportingQuarter selectedQuarter = OptSectionOneController.parseQuarterOr400(quarter);
        SectionOneBancoOverview overview = sectionOneService.overviewForBanco(selectedQuarter);

        List<ReportingQuarter> quarters = new ArrayList<>(
                ReportingQuarter.recentQuarters(ReportingQuarter.current(), RECENT_QUARTER_COUNT));
        if (!quarters.contains(selectedQuarter)) {
            quarters.add(selectedQuarter);
            quarters.sort((a, b) -> b.compareTo(a));
        }

        model.addAttribute("overview", overview);
        model.addAttribute("categories", SectionOneCategory.values());
        model.addAttribute("quarters", List.copyOf(quarters));
        model.addAttribute("selectedQuarter", selectedQuarter.code());
        return "reporting/banco-section-one";
    }
}
