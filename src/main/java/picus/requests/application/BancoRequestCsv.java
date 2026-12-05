package picus.requests.application;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Elenco delle pratiche del Banco in CSV (US-33): le stesse colonne della tabella a schermo, più posizione in coda e
 * giorni di attesa. Stesse regole del CSV del riepilogo trimestrale (US-17): UTF-8 con BOM per Excel, separatore
 * {@code ;}, righe {@code \r\n}, celle di testo neutralizzate contro la formula injection (prefisso {@code '}) e quotate
 * secondo RFC 4180. Non ci sono la nota della richiesta né altri dati dell'assistito (QS-03).
 */
public final class BancoRequestCsv {

    private static final String BOM = "\uFEFF";
    private static final String EOL = "\r\n";
    private static final String FORMULA_PREFIXES = "=+-@\t\r";
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Europe/Rome"));

    private BancoRequestCsv() {
    }

    /**
     * Scrive le righe nell'ordine ricevuto.
     *
     * @param rows righe dell'elenco, già filtrate e ordinate dal servizio
     * @return il file CSV in UTF-8 con BOM
     */
    public static byte[] of(List<BancoRequestRow> rows) {
        StringBuilder out = new StringBuilder(BOM);
        out.append("Numero;Misura;Destinatario;Arrivata il;Stato;Posizione in coda;Giorni di attesa").append(EOL);
        for (BancoRequestRow row : rows) {
            out.append(text(row.reference())).append(';')
                .append(text(row.measureName())).append(';')
                .append(text(row.recipientType().getLabel())).append(';')
                .append(when(row.arrivedAt())).append(';')
                .append(text(row.status().getLabel())).append(';')
                .append(row.queuePosition() == null ? "" : row.queuePosition()).append(';')
                .append(row.waitingDays() > 0 ? String.valueOf(row.waitingDays()) : "").append(EOL);
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String when(Instant instant) {
        return instant == null ? "" : WHEN.format(instant);
    }

    static String text(String value) {
        if (value == null) {
            return "";
        }
        String neutralized = !value.isEmpty() && FORMULA_PREFIXES.indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
        if (neutralized.matches("(?s).*[;\"\n\r].*")) {
            return "\"" + neutralized.replace("\"", "\"\"") + "\"";
        }
        return neutralized;
    }
}
