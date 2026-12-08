package picus.shared.domain;

import java.text.Normalizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Riconoscitore di indirizzi email nel testo libero (#174, QS-03): le note non devono contenere recapiti degli
 * assistiti. Riconosce gli indirizzi nella forma {@code nome@dominio.tld}, non quelli scritti per esteso
 * («mario chiocciola esempio punto it»). Usato dalle note della scheda operatore e delle richieste.
 *
 * <p>Domini internazionalizzati: un dominio si può scrivere in Unicode ({@code info@caffè.example}) o in Punycode
 * ({@code info@xn--caff-8oa.example}), e le due forme sono equivalenti. Per riconoscerle entrambe:
 * <ul>
 *   <li>il testo si normalizza in NFKC, così le varianti a larghezza piena ({@code ＠}, {@code ．}) diventano
 *       {@code @} e {@code .};</li>
 *   <li>i punti che IDNA accetta come separatori di etichetta ({@code 。 ｡}) diventano {@code .} (RFC 3490, 3.1);</li>
 *   <li>nelle etichette sono ammessi lettere, segni e cifre Unicode, il trattino e i caratteri contestuali che IDNA
 *       2008 ammette nei domini (RFC 5892, appendice A), tra cui il punto mediano catalano di {@code col·legi}.</li>
 * </ul>
 *
 * <p>Il dominio finisce alla prima etichetta, dopo la prima, di sole lettere (almeno due) o in Punycode
 * {@code xn--}. Quello che segue non conta: un indirizzo resta riconosciuto anche se dopo c'è un punto di fine
 * frase e del testo senza spazio («info@caffè.it。2 persone»).
 *
 * <p>Tempo lineare (#240): la regex trova solo «parte locale + @», con quantificatore possessivo e senza ripartire a
 * metà della parte locale; il dominio si legge poi con un ciclo che guarda ogni carattere una volta sola.
 */
public final class EmailAddressDetector {

    /** Caratteri contestuali IDNA 2008 (RFC 5892, appendice A): ZWNJ, ZWJ, punto mediano, keraia, geresh,
     *  gershayim, punto mediano katakana. */
    private static final String IDNA_CONTEXTUAL = "‌‍·͵׳״・";

    /**
     * Parte locale: lettere, segni e cifre Unicode (RFC 6531), i caratteri contestuali IDNA, il punto e i simboli
     * {@code atext} ammessi senza virgolette (RFC 5322, 3.2.3): {@code ! # $ % & ' * + / = ? ^ _ ` { | } ~ -}.
     */
    private static final String LOCAL_CHAR = "[\\p{L}\\p{M}\\p{N}" + IDNA_CONTEXTUAL + ".!#$%&'*+/=?^_`{|}~-]";
    private static final Pattern LOCAL_PART_AND_AT = Pattern.compile("(?<!" + LOCAL_CHAR + ")" + LOCAL_CHAR + "++@");
    private static final Pattern TOP_LEVEL_LABEL =
            Pattern.compile("[\\p{L}\\p{M}]{2,63}|xn--[a-z0-9-]{1,59}", Pattern.CASE_INSENSITIVE);
    private static final int MAX_LABEL_LENGTH = 63;

    /** Separatori di etichetta equivalenti al punto che NFKC non converte (RFC 3490, 3.1). */
    private static final Pattern IDEOGRAPHIC_DOTS = Pattern.compile("[\\u3002\\uFF61]");

    private EmailAddressDetector() {
    }

    /**
     * @param text testo libero da ispezionare (può essere {@code null})
     * @return {@code true} se il testo contiene almeno un indirizzo email, in qualsiasi forma equivalente
     */
    public static boolean containsEmailAddress(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String normalized = IDEOGRAPHIC_DOTS.matcher(Normalizer.normalize(text, Normalizer.Form.NFKC)).replaceAll(".");
        Matcher localPart = LOCAL_PART_AND_AT.matcher(normalized);
        while (localPart.find()) {
            if (domainHasTopLevelLabel(normalized, localPart.end())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Legge, una sola volta, le etichette separate da punti del dominio che inizia in {@code start}.
     *
     * @return {@code true} se dopo la prima etichetta ce n'è una intera di sole lettere o in Punycode
     */
    private static boolean domainHasTopLevelLabel(String text, int start) {
        int labelStart = start;
        boolean firstLabel = true;
        while (true) {
            int labelEnd = labelStart;
            while (labelEnd < text.length() && isLabelCodePoint(text.codePointAt(labelEnd))) {
                labelEnd += Character.charCount(text.codePointAt(labelEnd));
            }
            if (labelEnd == labelStart) {
                return false;
            }
            if (!firstLabel && labelEnd - labelStart <= MAX_LABEL_LENGTH
                    && TOP_LEVEL_LABEL.matcher(text.subSequence(labelStart, labelEnd)).matches()) {
                return true;
            }
            if (labelEnd + 1 >= text.length() || text.charAt(labelEnd) != '.') {
                return false;
            }
            firstLabel = false;
            labelStart = labelEnd + 1;
        }
    }

    /** Lettera, segno, cifra Unicode, trattino o carattere contestuale IDNA. */
    private static boolean isLabelCodePoint(int codePoint) {
        if (codePoint == '-' || IDNA_CONTEXTUAL.indexOf(codePoint) >= 0 || Character.isLetter(codePoint)) {
            return true;
        }
        int type = Character.getType(codePoint);
        return type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK
                || type == Character.COMBINING_SPACING_MARK || type == Character.DECIMAL_DIGIT_NUMBER
                || type == Character.LETTER_NUMBER || type == Character.OTHER_NUMBER;
    }
}
