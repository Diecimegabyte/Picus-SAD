package picus.reporting.web;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
import picus.reporting.application.OperatorQuarterlySheetStatusRowView;
import picus.reporting.application.OperatorSheetStatusCsv;
import picus.reporting.application.SectionOneDisplayStatus;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.RecipientCategory;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.reporting.application.RectifyOperatorSheetCommand;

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
     * @param anno anno scelto nel selettore, facoltativo (con {@code trimestre} prevale su {@code quarter})
     * @param trimestre trimestre da 1 a 4 scelto nel selettore, facoltativo
     * @param stato filtro facoltativo dell'elenco per stato, predefinito {@link StatusFilter#TUTTI}
     * @param model modello della vista
     * @return vista del riepilogo Banco
     */
    @GetMapping
    public String overview(@RequestParam(required = false) String quarter,
                           @RequestParam(required = false) Integer anno, @RequestParam(required = false) Integer trimestre,
                           @RequestParam(required = false) StatusFilter stato,
                           Model model) {
        ReportingQuarter currentQuarter = sheetService.currentQuarter();
        ReportingQuarter selectedQuarter = ReportingQuarterSupport.parseQuarterOr400(quarter, anno, trimestre, currentQuarter);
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
        // Si sollecita solo chi è in ritardo: prima della chiusura la scheda non è inviabile (US-15).
        boolean quarterOpen = !selectedQuarter.isClosedAt(currentQuarter);
        model.addAttribute("quarterOpen", quarterOpen);
        model.addAttribute("submissionOpensOn", selectedQuarter.endDate().plusDays(1));
        model.addAttribute("reminder", quarterOpen || toRemind.isEmpty() ? null : reminder(overview, toRemind));
        model.addAttribute("categories", RecipientCategory.values());
        ReportingQuarterSupport.addQuarterPicker(model, selectedQuarter, currentQuarter);
        return "reporting/banco-operator-sheets";
    }

    /**
     * Scarica in CSV le righe dell'elenco «Stato consegne per operatore» con il trimestre e il filtro della pagina (US-33).
     *
     * @param quarter codice trimestre facoltativo ({@code YYYY-Q#}), predefinito il trimestre corrente
     * @param stato filtro facoltativo per stato, predefinito {@link StatusFilter#TUTTI}
     * @return il file CSV come allegato
     */
    @GetMapping("/export.csv")
    public ResponseEntity<byte[]> exportCsv(@RequestParam(required = false) String quarter,
                                            @RequestParam(required = false) StatusFilter stato) {
        ReportingQuarter selectedQuarter = ReportingQuarterSupport.parseQuarterOr400(quarter, sheetService.currentQuarter());
        StatusFilter filter = stato != null ? stato : StatusFilter.TUTTI;
        List<OperatorQuarterlySheetStatusRowView> rows = sheetService.overviewForBanco(selectedQuarter).operatorStatuses()
                .stream().filter(filter::matches).toList();
        String suffix = filter == StatusFilter.TUTTI ? "" : "-" + filter.name().toLowerCase(Locale.ROOT).replace('_', '-');
        return CsvDownload.of("picus-schede-" + selectedQuarter.code() + suffix + ".csv", OperatorSheetStatusCsv.of(rows));
    }

    /**
     * Schede da sollecitare dell'ultimo trimestre chiuso: lo stesso trimestre contato dal badge del menu e dalla
     * Scrivania ({@code QuarterlySheetReminderService}). Prima il collegamento apriva il trimestre corrente,
     * ancora aperto, dove nessuno è in ritardo e il sollecito non c'è (revisione della PR #207).
     *
     * @return reindirizzamento all'elenco del trimestre precedente, filtrato sulle schede da sollecitare
     */
    @GetMapping("/da-sollecitare")
    public String toRemind() {
        return "redirect:/banco/reporting/sheets?quarter=" + sheetService.currentQuarter().previous().code()
            + "&stato=" + StatusFilter.DA_SOLLECITARE.name();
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
        model.addAttribute("categories", RecipientCategory.values());
        return "reporting/banco-operator-sheet-detail";
    }

    /**
     * Rettifica i dati anagrafici di una scheda trimestrale inviata (art. 16 GDPR, #175).
     */
    @PostMapping("/{sheetId}/rectify")
    public String rectify(
            @PathVariable UUID sheetId,
            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam String birthPlace,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthDate,
            @RequestParam String taxCode,
            RedirectAttributes redirect) {
        try {
            sheetService.rectifySubmittedSheet(
                    sheetId,
                    new RectifyOperatorSheetCommand(firstName, lastName, birthPlace, birthDate, taxCode));
            redirect.addFlashAttribute("rectified", true);
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("rectifyError", e.getMessage());
        }
        return "redirect:/banco/reporting/sheets/" + sheetId;
    }

    @PostMapping("/{sheetId}/minister-submission")
    public String recordMinisterSubmission(
            @PathVariable UUID sheetId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate submittedOn,
            RedirectAttributes redirect) {
        try {
            sheetService.recordMinisterSubmission(sheetId, submittedOn);
            redirect.addFlashAttribute("ministerSubmissionRecorded", true);
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("ministerSubmissionError", e.getMessage());
        }
        return "redirect:/banco/reporting/sheets/" + sheetId;
    }

    /** Da sollecitare: account attivo e scheda non ancora inviata (bozza, mancante o scaduta). */
    private static boolean toRemind(OperatorQuarterlySheetStatusRowView row) {
        return row.activeAccount() && row.status() != SectionOneDisplayStatus.SUBMITTED;
    }

    /**
     * Sollecito proposto al form di invio delle comunicazioni (US-18 AC 2, ADR-011 OQ-13).
     *
     * <p>La pagina lo invia con una POST di sola preparazione: gli identificativi viaggiano nel corpo e non
     * nell'URL, che con centinaia di operatori supererebbe il limite delle intestazioni del server. Nulla viene
     * inviato: {@code reporting} non chiama {@code communications} e il Banco rilegge e invia a mano.
     */
    private static ReminderDraft reminder(BancoOperatorSheetsOverview overview, List<OperatorQuarterlySheetStatusRowView> toRemind) {
        String deadline = overview.submissionDeadline().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        return new ReminderDraft(
                "Sollecito: scheda trimestrale del " + overview.quarterLabel(),
                "Non risulta ancora inviata la tua scheda trimestrale del " + overview.quarterLabel()
                        + ". La scadenza indicativa è il " + deadline + ". Puoi completarla e inviarla dalla voce "
                        + "«Scheda trimestrale» della tua area. Se l'hai già inviata, ignora questo messaggio.",
                toRemind.stream().map(OperatorQuarterlySheetStatusRowView::operatorAccountId).toList());
    }

    /**
     * Contenuto del sollecito da precompilare nel form delle comunicazioni.
     *
     * @param title oggetto
     * @param content testo
     * @param selectedIds operatori da spuntare
     */
    public record ReminderDraft(String title, String content, List<UUID> selectedIds) {
    }

    /** Filtro dell'elenco per stato della scheda; «Da sollecitare» unisce bozze, mancanti e scadute degli account attivi. */
    public enum StatusFilter {
        TUTTI("Tutti"),
        DA_SOLLECITARE("Da sollecitare"),
        MISSING("Mancante"),
        DRAFT("Bozza"),
        EXPIRED("Scaduta"),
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
