package picus.shared.domain;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Riconoscitore condiviso di codici fiscali italiani nel testo libero (QS-03).
 *
 * <p>Verifica sia il formato standard (incluse le sostituzioni per omocodia e le lettere valide
 * per il mese di nascita) sia il carattere di controllo finale (16° carattere).
 */
public final class ItalianTaxCodeDetector {

    private static final Pattern EMBEDDED_FISCAL_CODE = Pattern.compile(
            "(?<![A-Z0-9])[A-Z]{6}[0-9LMNPQRSTUV]{2}[ABCDEHLMPRST][0-9LMNPQRSTUV]{2}[A-Z][0-9LMNPQRSTUV]{3}[A-Z](?![A-Z0-9])");

    private static final int[] ODD_LETTERS = {
            1, 0, 5, 7, 9, 13, 15, 17, 19, 21, 2, 4, 18, 20, 11, 3, 6, 8, 12, 14, 16, 10, 22, 25, 24, 23
    };

    private static final int[] ODD_DIGITS = {1, 0, 5, 7, 9, 13, 15, 17, 19, 21};

    private ItalianTaxCodeDetector() {
    }

    /**
     * Verifica se il testo contiene almeno un codice fiscale italiano syntatticamente valido
     * e con carattere di controllo corretto.
     *
     * @param text testo libero da ispezionare (può essere {@code null})
     * @return {@code true} se viene rilevato almeno un codice fiscale valido
     */
    public static boolean containsFiscalCode(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        Matcher matcher = EMBEDDED_FISCAL_CODE.matcher(text.toUpperCase(Locale.ROOT));
        while (matcher.find()) {
            if (hasValidChecksum(matcher.group())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Verifica il carattere di controllo di un codice fiscale italiano di 16 caratteri già normalizzato
     * in maiuscolo e conforme al formato standard.
     *
     * @param normalizedCode codice fiscale di 16 caratteri in maiuscolo
     * @return {@code true} se il carattere di controllo corrisponde
     */
    public static boolean hasValidChecksum(String normalizedCode) {
        if (normalizedCode == null || normalizedCode.length() != 16) {
            return false;
        }
        int total = 0;
        for (int i = 0; i < 15; i++) {
            char c = normalizedCode.charAt(i);
            boolean digit = c >= '0' && c <= '9';
            total += i % 2 == 0
                    ? (digit ? ODD_DIGITS[c - '0'] : ODD_LETTERS[c - 'A'])
                    : (digit ? c - '0' : c - 'A');
        }
        return normalizedCode.charAt(15) == (char) ('A' + total % 26);
    }
}