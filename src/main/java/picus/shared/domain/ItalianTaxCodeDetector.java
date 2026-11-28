package picus.shared.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Riconoscitore condiviso di codici fiscali italiani (QS-03).
 *
 * <p>Separa il riconoscimento sintattico prudenziale nel testo libero
 * ({@link #containsPossibleFiscalCode(String)}, che blocca anche eventuali refusi sull'ultima
 * lettera di controllo) dalla validazione completa di formato e carattere di controllo
 * ({@link #isValidFiscalCode(String)}) destinata ai campi strutturati.
 */
public final class ItalianTaxCodeDetector {

    private static final String FISCAL_CODE_BODY =
            "[A-Z]{6}[0-9LMNPQRSTUV]{2}[ABCDEHLMPRST][0-9LMNPQRSTUV]{2}[A-Z][0-9LMNPQRSTUV]{3}[A-Z]";

    private static final Pattern FULL_FISCAL_CODE = Pattern.compile("^" + FISCAL_CODE_BODY + "$");

    private static final Pattern EMBEDDED_FISCAL_CODE = Pattern.compile(
            "(?<![A-Z0-9])" + FISCAL_CODE_BODY + "(?![A-Z0-9])");

    private static final int[] ODD_LETTERS = {
            1, 0, 5, 7, 9, 13, 15, 17, 19, 21, 2, 4, 18, 20, 11, 3, 6, 8, 12, 14, 16, 10, 22, 25, 24, 23
    };

    private static final int[] ODD_DIGITS = {1, 0, 5, 7, 9, 13, 15, 17, 19, 21};

    private ItalianTaxCodeDetector() {
    }

    /**
     * Verifica se il testo libero contiene almeno una sequenza di 16 caratteri compatibile
     * con un codice fiscale italiano (incluse varianti di omocodia e minuscole),
     * indipendentemente dalla correttezza del carattere di controllo finale (QS-03).
     *
     * @param text testo libero da ispezionare (può essere {@code null})
     * @return {@code true} se viene rilevato un possibile codice fiscale
     */
    public static boolean containsPossibleFiscalCode(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return EMBEDDED_FISCAL_CODE.matcher(text.toUpperCase(Locale.ROOT)).find();
    }

    /**
     * Verifica se un singolo valore rispetta il formato sintattico di 16 caratteri del codice
     * fiscale italiano (incluse le sostituzioni di omocodia), senza verificare il carattere di controllo.
     *
     * @param code valore da verificare (può essere {@code null})
     * @return {@code true} se il formato di 16 caratteri è valido
     */
    public static boolean matchesSyntax(String code) {
        if (code == null) {
            return false;
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        return FULL_FISCAL_CODE.matcher(normalized).matches();
    }

    /**
     * Verifica completa di formato (incluse omocodie) e carattere di controllo (16° carattere)
     * per campi strutturati che richiedono un codice fiscale formalmente valido.
     *
     * @param code codice fiscale da validare (può essere {@code null})
     * @return {@code true} se formato e carattere di controllo sono entrambi validi
     */
    public static boolean isValidFiscalCode(String code) {
        if (code == null) {
            return false;
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        return FULL_FISCAL_CODE.matcher(normalized).matches() && hasValidChecksum(normalized);
    }

    private static boolean hasValidChecksum(String normalizedCode) {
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