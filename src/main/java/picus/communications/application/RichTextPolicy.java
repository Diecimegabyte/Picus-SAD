package picus.communications.application;

import java.util.regex.Pattern;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;

/**
 * Lista chiusa di tag ammessi nel testo formattato delle comunicazioni (ADR-012, punto 1). Tutto il resto viene tolto,
 * il testo resta. È l'unica garanzia contro l'XSS memorizzato: l'editor nel browser è solo comodità.
 *
 * <ul>
 *   <li>Blocchi: {@code p}, {@code div}, {@code h3}, {@code h4}, {@code ul}, {@code ol}, {@code li}, {@code br}.</li>
 *   <li>Testo: {@code b}, {@code strong}, {@code i}, {@code em}, {@code u}, {@code s}, {@code strike}.</li>
 *   <li>Collegamenti: {@code a} solo con {@code href} {@code https}, con {@code rel="noopener noreferrer nofollow"}.</li>
 *   <li>Colori: {@code span} solo con una classe della tavolozza (contrasto AA su fondo chiaro).</li>
 * </ul>
 * Niente attributi {@code style}, immagini, tabelle, script, iframe o form.
 */
final class RichTextPolicy {

    /** Classi della tavolozza: le stesse di {@code static/css/picus.css} e di {@code static/js/editor.js}. */
    static final Pattern PALETTE = Pattern.compile("c-testo|c-oliva|c-arancio|c-rosso|c-blu|c-viola|evidenziato");

    private static final PolicyFactory POLICY = new HtmlPolicyBuilder()
        .allowElements("p", "div", "br", "h3", "h4", "b", "strong", "i", "em", "u", "s", "strike", "ul", "ol", "li", "span", "a")
        .allowAttributes("class").matching(PALETTE).onElements("span")
        .allowAttributes("href").onElements("a")
        .allowUrlProtocols("https")
        .requireRelsOnLinks("noopener", "noreferrer", "nofollow")
        .allowWithoutAttributes("span")
        .toFactory();

    private RichTextPolicy() {
    }

    /**
     * Pulisce il testo formattato con la lista chiusa di tag.
     *
     * @param html testo arrivato dal form
     * @return HTML sicuro da salvare e mostrare
     */
    static String sanitize(String html) {
        return html == null ? "" : POLICY.sanitize(html).trim();
    }
}
