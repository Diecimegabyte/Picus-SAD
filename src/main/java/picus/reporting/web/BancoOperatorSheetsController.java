package picus.reporting.web;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import picus.reporting.application.BancoOperatorSheetDetailView;
import picus.reporting.application.BancoOperatorSheetsOverview;
import picus.reporting.application.OperatorQuarterlySheetService;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;

/**
 * Consultazione delle schede trimestrali degli operatori pagati dal Banco (US-15, US-16, ADR-011).
 *
 * <p>Il Banco consulta lo stato di consegna (Inviata / Bozza / Mancante) e apre il dettaglio
 * esclusivamente delle schede già inviate.
 */
@Controller
@RequestMapping("/banco/reporting/sheets")
@PreAuthorize("hasRole('OPERATORE_BANCO')")
@RequiredArgsConstructor
public class BancoOperatorSheetsController {

    private final OperatorQuarterlySheetService sheetService;

    /**
     * Mostra l'elenco degli operatori attesi per il trimestre e gli aggregati delle schede inviate.
     *
     * @param quarter codice trimestre facoltativo ({@code YYYY-Q#}), predefinito il trimestre corrente
     * @param model modello della vista
     * @return vista del riepilogo Banco
     */
    @GetMapping
    public String overview(@RequestParam(required = false) String quarter, Model model) {
        ReportingQuarter currentQuarter = sheetService.currentQuarter();
        ReportingQuarter selectedQuarter = ReportingQuarterSupport.parseQuarterOr400(quarter, currentQuarter);
        BancoOperatorSheetsOverview overview = sheetService.overviewForBanco(selectedQuarter);

        model.addAttribute("overview", overview);
        model.addAttribute("categories", SectionOneCategory.values());
        model.addAttribute("quarters", ReportingQuarterSupport.selectableQuarters(selectedQuarter, currentQuarter));
        model.addAttribute("selectedQuarter", selectedQuarter.code());
        return "reporting/banco-operator-sheets";
    }

    /**
     * Mostra il dettaglio completo di una scheda trimestrale inviata. Le schede in bozza o assenti
     * producono {@code 404 Not Found} uniforme.
     *
     * @param sheetId identificativo della scheda
     * @param model modello della vista
     * @return vista di dettaglio per il Banco
     */
    @GetMapping("/{sheetId}")
    public String detail(@PathVariable UUID sheetId, Model model) {
        BancoOperatorSheetDetailView detail = sheetService.detailForBanco(sheetId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Scheda trimestrale non trovata o non ancora inviata."));

        model.addAttribute("detail", detail);
        model.addAttribute("categories", SectionOneCategory.values());
        return "reporting/banco-operator-sheet-detail";
    }
}
