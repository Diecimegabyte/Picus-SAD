package picus.reporting.web;

import java.time.format.DateTimeFormatter;
import java.util.List;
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
import org.springframework.web.util.UriComponentsBuilder;
import picus.reporting.application.BancoOperatorSheetDetailView;
import picus.reporting.application.BancoOperatorSheetsOverview;
import picus.reporting.application.OperatorQuarterlySheetService;
import picus.reporting.application.OperatorQuarterlySheetStatusRowView;
import picus.reporting.application.SectionOneDisplayStatus;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;

/**
 * Consultazione delle schede trimestrali degli operatori pagati dal Banco (US-15, US-16, ADR-011).
 *
 * <p>Il Banco consulta lo stato di consegna (Inviata / Bozza / Mancante) e apre il dettaglio
 * esclusivamente delle schede già inviate. Dalla stessa pagina filtra per stato e apre il sollecito
 * per chi non ha ancora inviato (US-18).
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
     * @param stato filtro facoltativo dell'elenco per stato, predefinito {@link StatusFilter#TUTTI}
     * @param model modello della vista
     * @return vista del riepilogo Banco
     */
    @GetMapping
    public String overview(@RequestParam(required = false) String quarter,
                           @RequestParam(required = false) StatusFilter stato,
                           Model model) {
        ReportingQuarter currentQuarter = sheetService.currentQuarter();
        ReportingQuarter selectedQuarter = ReportingQuarterSupport.parseQuarterOr400(quarter, currentQuarter);
        BancoOperatorSheetsOverview overview = sheetService.overviewForBanco(selectedQuarter);
        StatusFilter filter = stato != null ? stato : StatusFilter.TUTTI;
        List<OperatorQuarterlySheetStatusRowView> toRemind = overview.operatorStatuses().stream()
                .filter(BancoOperatorSheetsController::toRemind)
                .toList();

        model.addAttribute("overview", overview);
        model.addAttribute("rows", overview.operatorStatuses().stream().filter(filter::matches).toList());
        model.addAttribute("statusFilters", StatusFilter.values());
        model.addAttribute("selectedFilter", filter);
        model.addAttribute("toRemindCount", toRemind.size());
        model.addAttribute("reminderUrl", toRemind.isEmpty() ? null : reminderUrl(overview, toRemind));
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

    /** Da sollecitare: account attivo e scheda non ancora inviata (bozza o mancante). */
    private static boolean toRemind(OperatorQuarterlySheetStatusRowView row) {
        return row.activeAccount() && row.status() != SectionOneDisplayStatus.SUBMITTED;
    }

    /**
     * Indirizzo del form di invio delle comunicazioni già compilato con il sollecito (US-18 AC 2, ADR-011 OQ-13).
     * È solo un link: {@code reporting} non chiama {@code communications} e il Banco rilegge e invia a mano.
     */
    private static String reminderUrl(BancoOperatorSheetsOverview overview, List<OperatorQuarterlySheetStatusRowView> toRemind) {
        String deadline = overview.submissionDeadline().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        return UriComponentsBuilder.fromPath("/banco/communications")
                .queryParam("audience", "OPERATORI_SCELTI")
                .queryParam("category", "QUARTERLY_REPORT_REMINDER")
                .queryParam("title", "Sollecito: scheda trimestrale del " + overview.quarterLabel())
                .queryParam("content", "Non risulta ancora inviata la tua scheda trimestrale del " + overview.quarterLabel()
                        + ". La scadenza indicativa è il " + deadline + ". Puoi completarla e inviarla dalla voce "
                        + "«Scheda trimestrale» della tua area. Se l'hai già inviata, ignora questo messaggio.")
                .queryParam("selectedIds", toRemind.stream().map(r -> r.operatorAccountId().toString()).toArray())
                .encode()
                .build()
                .toUriString();
    }

    /** Filtro dell'elenco per stato della scheda; «Da sollecitare» unisce bozze e mancanti degli account attivi. */
    public enum StatusFilter {
        TUTTI("Tutti"),
        DA_SOLLECITARE("Da sollecitare"),
        MISSING("Mancante"),
        DRAFT("Bozza"),
        SUBMITTED("Inviata");

        private final String label;

        StatusFilter(String label) {
            this.label = label;
        }

        /**
         * Etichetta mostrata nel filtro.
         *
         * @return testo in italiano
         */
        public String label() {
            return label;
        }

        boolean matches(OperatorQuarterlySheetStatusRowView row) {
            return switch (this) {
                case TUTTI -> true;
                case DA_SOLLECITARE -> toRemind(row);
                default -> row.status().name().equals(name());
            };
        }
    }
}
