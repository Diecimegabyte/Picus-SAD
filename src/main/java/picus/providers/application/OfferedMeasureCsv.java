package picus.providers.application;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Offerta delle OPT in CSV per il Banco (US-33): una riga per OPT e misura dichiarata, con comune, provincia e fasce
 * settimanali. Stesse regole del CSV del riepilogo trimestrale (US-17): UTF-8 con BOM per Excel, separatore {@code ;},
 * righe {@code \r\n}, celle di testo neutralizzate contro la formula injection (prefisso {@code '}) e quotate secondo
 * RFC 4180, perché nomi e comuni li scrivono gli utenti.
 */
public final class OfferedMeasureCsv {

    private static final String BOM = "\uFEFF";
    private static final String EOL = "\r\n";
    private static final String FORMULA_PREFIXES = "=+-@\t\r";

    private OfferedMeasureCsv() {
    }

    /**
     * Una riga del file, con i testi già pronti come li mostra la pagina.
     *
     * @param opt nome dell'OPT
     * @param municipality comune dell'OPT
     * @param province provincia del comune
     * @param measure misura dichiarata
     * @param slots fasce settimanali, per esempio «Lunedì 09:00–12:00»
     */
    public record Row(String opt, String municipality, String province, String measure, List<String> slots) {
        public Row {
            slots = List.copyOf(slots);
        }
    }

    /**
     * Scrive le righe nell'ordine ricevuto.
     *
     * @param rows righe già filtrate e ordinate
     * @return il file CSV in UTF-8 con BOM
     */
    public static byte[] of(List<Row> rows) {
        StringBuilder out = new StringBuilder(BOM);
        out.append("OPT;Comune;Provincia;Misura;Fasce settimanali").append(EOL);
        for (Row row : rows) {
            out.append(text(row.opt())).append(';')
                .append(text(row.municipality())).append(';')
                .append(text(row.province())).append(';')
                .append(text(row.measure())).append(';')
                .append(text(String.join(", ", row.slots()))).append(EOL);
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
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
