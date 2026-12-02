package picus.reporting.web;

import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import picus.reporting.application.QuarterlySummaryCsv;
import picus.reporting.application.QuarterlySummaryService;
import picus.reporting.application.QuarterlySummaryView;
import picus.reporting.application.SummarySection;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;

/**
 * Riepilogo trimestrale per il portale del Banco (US-17, ADR-011): tabelle a schermo e download CSV delle tre sezioni.
 * Il controller legge i parametri, chiama il servizio e costruisce la risposta; non calcola nulla.
 */
@Controller
@RequestMapping("/banco/reporting/summary")
@PreAuthorize("hasRole('OPERATORE_BANCO')")
@RequiredArgsConstructor
public class BancoQuarterlySummaryController {

    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final QuarterlySummaryService summaryService;

    /**
     * Mostra le tre tabelle del riepilogo per il trimestre scelto, predefinito il trimestre corrente.
     *
     * @param quarter codice trimestre facoltativo ({@code YYYY-Q#})
     * @param anno anno scelto nel selettore, facoltativo (con {@code trimestre} prevale su {@code quarter})
     * @param trimestre trimestre da 1 a 4 scelto nel selettore, facoltativo
     * @param model modello della vista
     * @return vista del riepilogo trimestrale
     */
    @GetMapping
    public String summary(@RequestParam(required = false) String quarter,
                          @RequestParam(required = false) Integer anno, @RequestParam(required = false) Integer trimestre, Model model) {
        ReportingQuarter currentQuarter = summaryService.currentQuarter();
        ReportingQuarter selectedQuarter = ReportingQuarterSupport.parseQuarterOr400(quarter, anno, trimestre, currentQuarter);

        model.addAttribute("summary", summaryService.summaryFor(selectedQuarter));
        model.addAttribute("categories", SectionOneCategory.values());
        ReportingQuarterSupport.addQuarterPicker(model, selectedQuarter, currentQuarter);
        model.addAttribute("sections", SummarySection.values());
        return "reporting/banco-quarterly-summary";
    }

    /**
     * Scarica una sezione del riepilogo come CSV (UTF-8 con BOM).
     *
     * @param section slug della sezione: {@code operatori}, {@code opt} o {@code sezione-1}
     * @param quarter codice trimestre facoltativo ({@code YYYY-Q#})
     * @return il file CSV come allegato
     */
    @GetMapping("/export/{section}.csv")
    public ResponseEntity<Resource> export(
            @PathVariable String section,
            @RequestParam(required = false) String quarter) {
        SummarySection summarySection = SummarySection.fromSlug(section)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sezione non trovata."));
        ReportingQuarter selectedQuarter = ReportingQuarterSupport.parseQuarterOr400(
                quarter, summaryService.currentQuarter());
        QuarterlySummaryView summary = summaryService.summaryFor(selectedQuarter);

        String fileName = "picus-" + summarySection.slug() + "-" + selectedQuarter.code() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(CSV)
                .body(new ByteArrayResource(QuarterlySummaryCsv.render(summary, summarySection)));
    }
}
