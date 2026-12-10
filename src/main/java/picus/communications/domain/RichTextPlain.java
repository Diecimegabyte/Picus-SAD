package picus.communications.domain;

import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Testo semplice ricavato da un testo formattato già pulito (ADR-012): i blocchi diventano righe, i tag spariscono,
 * le entità più comuni tornano caratteri. Serve per anteprime, controllo del codice fiscale ed email in solo testo.
 *
 * <p>Lavora solo su HTML prodotto dalla lista chiusa di tag di {@code RichTextPolicy}: non è un parser generico.
 */
final class RichTextPlain {

    private static final Pattern BLOCK_END = Pattern.compile("(?i)</(p|div|h3|h4|li)>|<br\\s*/?>");
    private static final Pattern LIST_ITEM = Pattern.compile("(?i)<li[^>]*>");
    private static final Pattern TAG = Pattern.compile("<[^>]+>");
    private static final Pattern BLANK_LINES = Pattern.compile("\\n{3,}");
    /**
     * Entità prodotte dal sanitizzatore: le principali per nome e tutte quelle numeriche, che usa per esempio per le
     * emoji ({@code &#x1f642;}) (#265).
     */
    private static final Pattern ENTITY =
        Pattern.compile("&(?:(nbsp|lt|gt|quot|amp|apos)|#[xX]([0-9a-fA-F]{1,6})|#([0-9]{1,7}));");
    private static final Map<String, String> NAMED = Map.of(
        "nbsp", " ", "lt", "<", "gt", ">", "quot", "\"", "amp", "&", "apos", "'");

    private RichTextPlain() {
    }

    static String toPlainText(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        String text = BLOCK_END.matcher(html).replaceAll("\n");
        text = LIST_ITEM.matcher(text).replaceAll("• ");
        text = TAG.matcher(text).replaceAll("");
        // Un solo passaggio, come il browser: ogni entità conta come il carattere che rappresenta, così il contatore
        // dell'editor e il server danno la stessa lunghezza (#265), e "&amp;#64;" resta il testo "&#64;".
        text = ENTITY.matcher(text).replaceAll(match -> Matcher.quoteReplacement(decode(match)));
        text = text.replace("\u00a0", " ");
        return BLANK_LINES.matcher(text.replace("\r", "")).replaceAll("\n\n").trim();
    }

    private static String decode(MatchResult entity) {
        if (entity.group(1) != null) {
            return NAMED.get(entity.group(1));
        }
        int codePoint = entity.group(2) != null
            ? Integer.parseInt(entity.group(2), 16) : Integer.parseInt(entity.group(3));
        boolean valid = codePoint > 0 && codePoint <= Character.MAX_CODE_POINT
            && !(codePoint >= Character.MIN_SURROGATE && codePoint <= Character.MAX_SURROGATE);
        return valid ? new String(Character.toChars(codePoint)) : entity.group();
    }
}
