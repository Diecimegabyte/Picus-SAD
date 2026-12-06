package picus.communications.application;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Registro di lettura di una comunicazione in CSV (US-14, #149): una riga per destinatario con prima apertura e prima
 * conferma. Stesse regole del CSV del riepilogo trimestrale (US-17): UTF-8 con BOM per Excel, separatore {@code ;},
 * righe {@code \r\n}, celle di testo neutralizzate contro la formula injection. Solo nomi delle OPT e degli operatori,
 * nessun dato degli assistiti (QS-03).
 */
public final class ReadReceiptCsv {

    private static final String BOM = "\uFEFF";
    private static final String EOL = "\r\n";
    private static final String FORMULA_PREFIXES = "=+-@\t\r";
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Europe/Rome"));

    private ReadReceiptCsv() {
    }

    /**
     * Scrive il registro.
     *
     * @param receipts righe del registro, già in ordine di nome
     * @return il file CSV in UTF-8
     */
    public static byte[] of(List<ReadReceiptView> receipts) {
        StringBuilder out = new StringBuilder(BOM);
        out.append("Destinatario;Tipo;Aperta;Lettura confermata").append(EOL);
        for (ReadReceiptView r : receipts) {
            out.append(text(r.displayName())).append(';')
                .append(r.kind().name().equals("OPT") ? "OPT" : "Operatore").append(';')
                .append(when(r.openedAt())).append(';')
                .append(r.confirmed() ? when(r.confirmedAt()) : "Da confermare").append(EOL);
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
