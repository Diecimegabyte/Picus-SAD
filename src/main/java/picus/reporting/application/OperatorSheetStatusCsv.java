package picus.reporting.application;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

/**
 * Stato delle consegne delle schede trimestrali in CSV per il Banco (US-33): le colonne della tabella della pagina.
 * Usa le regole di {@link QuarterlySummaryCsv} (US-17): UTF-8 con BOM, separatore {@code ;}, decimali con la virgola,
 * celle di testo neutralizzate contro la formula injection. Ore e destinatari ci sono solo per le schede inviate,
 * come nelle righe che il servizio prepara: i dati delle bozze restano privati (QS-04, US-16).
 */
public final class OperatorSheetStatusCsv {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Europe/Rome"));

    private OperatorSheetStatusCsv() {
    }

    /**
     * Scrive le righe nell'ordine ricevuto.
     *
     * @param rows righe dell'elenco, già filtrate per stato
     * @return il file CSV in UTF-8 con BOM
     */
    public static byte[] of(List<OperatorQuarterlySheetStatusRowView> rows) {
        StringBuilder out = new StringBuilder(QuarterlySummaryCsv.BOM);
        QuarterlySummaryCsv.line(out, Arrays.asList("Operatore", "Username", "Tipologia", "Account attivo", "Stato",
                "Oltre scadenza", "Ore", "Destinatari", "Ultimo salvataggio", "Data invio"));
        for (OperatorQuarterlySheetStatusRowView row : rows) {
            QuarterlySummaryCsv.line(out, Arrays.asList(
                    QuarterlySummaryCsv.text(row.operatorDisplayName()),
                    QuarterlySummaryCsv.text(row.operatorUsername()),
                    QuarterlySummaryCsv.text(row.operatorTypeLabel()),
                    row.activeAccount() ? "Sì" : "No",
                    row.status().getLabel(),
                    row.submittedLate() ? "Sì" : "No",
                    QuarterlySummaryCsv.decimal(row.hoursWorked()),
                    row.totalBeneficiariesCount() == null ? "" : String.valueOf(row.totalBeneficiariesCount()),
                    when(row.updatedAt()),
                    when(row.submittedAt())));
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String when(Instant instant) {
        return instant == null ? "" : WHEN.format(instant);
    }
}
