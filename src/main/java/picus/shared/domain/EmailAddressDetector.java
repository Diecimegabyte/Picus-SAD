package picus.shared.domain;

import java.util.regex.Pattern;

/**
 * Riconoscitore di indirizzi email nel testo libero (#174, QS-03): le note non devono contenere recapiti degli
 * assistiti. Riconosce gli indirizzi nella forma {@code nome@dominio.tld}, non quelli scritti per esteso
 * («mario chiocciola esempio punto it»). Usato dalle note della scheda operatore e delle richieste.
 */
public final class EmailAddressDetector {

    // Tempo lineare (#240): quantificatori possessivi, nessuna ripartenza a metà della parte locale (primo
    // lookbehind) e ultima etichetta del dominio di sole lettere, almeno due, o Punycode xn-- (secondo lookbehind).
    // Lettere, segni diacritici e cifre Unicode (\p{L}, \p{M}, \p{N}) coprono anche i domini internazionalizzati
    // scritti in chiaro, come info@caffè.example, e le parti locali non ASCII (#174).
    private static final String LOCAL_CHAR = "[\\p{L}\\p{M}\\p{N}._%+-]";
    private static final String LABEL_CHAR = "[\\p{L}\\p{M}\\p{N}-]";
    static final Pattern EMBEDDED_EMAIL = Pattern.compile(
            "(?<!" + LOCAL_CHAR + ")" + LOCAL_CHAR + "++@" + LABEL_CHAR + "++(?:\\." + LABEL_CHAR + "++)++"
                    + "(?<=\\.(?:[\\p{L}\\p{M}]{2,63}|XN--[A-Z0-9-]{1,59}))",
            Pattern.CASE_INSENSITIVE);

    private EmailAddressDetector() {
    }

    /**
     * @param text testo libero da ispezionare (può essere {@code null})
     * @return {@code true} se il testo contiene almeno un indirizzo email
     */
    public static boolean containsEmailAddress(String text) {
        return text != null && !text.isBlank() && EMBEDDED_EMAIL.matcher(text).find();
    }
}
