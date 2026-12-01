package picus.communications.domain;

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

    private RichTextPlain() {
    }

    static String toPlainText(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        String text = BLOCK_END.matcher(html).replaceAll("\n");
        text = LIST_ITEM.matcher(text).replaceAll("• ");
        text = TAG.matcher(text).replaceAll("");
        text = text.replace("&nbsp;", " ").replace("&#160;", " ")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#34;", "\"")
            .replace("&#39;", "'").replace("&#64;", "@").replace("&#61;", "=").replace("&#43;", "+")
            .replace("&#96;", "`").replace("&amp;", "&");
        return BLANK_LINES.matcher(text.replace("\r", "")).replaceAll("\n\n").trim();
    }
}
