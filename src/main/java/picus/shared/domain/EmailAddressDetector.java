package picus.shared.domain;

import java.text.Normalizer;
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
 */
public final class EmailAddressDetector {

    /** Caratteri contestuali IDNA 2008 (RFC 5892, appendice A): ZWNJ, ZWJ, punto mediano, keraia, geresh,
     *  gershayim, punto mediano katakana. */
    private static final String IDNA_CONTEXTUAL = "\\u200C\\u200D\\u00B7\\u0375\\u05F3\\u05F4\\u30FB";

    // Tempo lineare (#240): quantificatori possessivi, nessuna ripartenza a metà della parte locale (primo
    // lookbehind) e ultima etichetta del dominio di sole lettere, almeno due, o Punycode xn-- (secondo lookbehind).
    private static final String LOCAL_CHAR = "[\\p{L}\\p{M}\\p{N}" + IDNA_CONTEXTUAL + "._%+-]";
    private static final String LABEL_CHAR = "[\\p{L}\\p{M}\\p{N}" + IDNA_CONTEXTUAL + "-]";
    static final Pattern EMBEDDED_EMAIL = Pattern.compile(
            "(?<!" + LOCAL_CHAR + ")" + LOCAL_CHAR + "++@" + LABEL_CHAR + "++(?:\\." + LABEL_CHAR + "++)++"
                    + "(?<=\\.(?:[\\p{L}\\p{M}]{2,63}|XN--[A-Z0-9-]{1,59}))",
            Pattern.CASE_INSENSITIVE);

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
        return EMBEDDED_EMAIL.matcher(normalized).find();
    }
}
