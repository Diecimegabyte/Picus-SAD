package picus.reporting.web;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valori dei campi {@code type="number"} come li invia il browser (#264). Il browser invia il testo scritto
 * dall'utente se è un "valid floating-point number" dell'HTML: oltre a {@code 5} anche {@code 5.0}, {@code .5},
 * {@code -0}, {@code 1e3} e {@code 0005}. Con {@code step="1"} li considera interi validi, quindi il server deve fare
 * lo stesso.
 */
final class HtmlNumberInput {

    /** Sintassi HTML del "valid floating-point number": segno, parte intera, decimali, esponente. */
    private static final Pattern FLOATING_POINT =
            Pattern.compile("(-?)(\\d*)(?:\\.(\\d+))?(?:[eE]([+-]?\\d+))?");
    /**
     * Cifre significative convertite in BigDecimal. Nessun valore valido delle schede ne ha più di 9; il limite evita
     * di convertire stringhe di milioni di cifre, che invece si possono scrivere (per esempio con zeri iniziali).
     */
    private static final int MAX_DIGITS = 64;
    /** Scala massima, in valore assoluto: oltre, il numero è comunque enorme o troppo piccolo per le schede. */
    private static final long MAX_SCALE = 999_999_999L;
    private static final BigDecimal INT_MIN = BigDecimal.valueOf(Integer.MIN_VALUE);
    private static final BigDecimal INT_MAX = BigDecimal.valueOf(Integer.MAX_VALUE);

    private HtmlNumberInput() {
    }

    /**
     * Il numero scritto, o vuoto se il browser non lo considererebbe un numero. Il testo non viene convertito per
     * intero: zeri iniziali e finali non cambiano il valore e si tolgono; se restano più di {@link #MAX_DIGITS} cifre,
     * quelle in eccesso diventano una sola cifra 1 finale (la cifra "sticky" degli arrotondamenti). Così intervallo,
     * interezza e numero di decimali restano quelli del valore scritto, che è comunque fuori dai limiti delle schede.
     */
    static Optional<BigDecimal> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        Matcher number = FLOATING_POINT.matcher(raw);
        if (!number.matches() || number.group(2).isEmpty() && number.group(3) == null) {
            return Optional.empty();
        }
        String fraction = number.group(3) == null ? "" : number.group(3);
        String digits = number.group(2) + fraction;
        int first = 0;
        while (first < digits.length() && digits.charAt(first) == '0') {
            first++;
        }
        if (first == digits.length()) {
            return Optional.of(BigDecimal.ZERO);
        }
        int end = digits.length();
        while (digits.charAt(end - 1) == '0') {
            end--;
        }
        // Valore = cifre significative × 10^-scale.
        long scale = (long) fraction.length() - (digits.length() - end) - exponent(number.group(4));
        String significant = digits.substring(first, end);
        if (significant.length() > MAX_DIGITS) {
            scale -= significant.length() - (MAX_DIGITS + 1);
            significant = significant.substring(0, MAX_DIGITS) + "1";
        }
        int boundedScale = (int) Math.max(-MAX_SCALE, Math.min(MAX_SCALE, scale));
        BigDecimal value = new BigDecimal(new BigInteger(significant), boundedScale);
        return Optional.of(number.group(1).isEmpty() ? value : value.negate());
    }

    /** Esponente scritto, limitato: uno con più di 12 cifre significative è comunque oltre {@link #MAX_SCALE}. */
    private static long exponent(String raw) {
        if (raw == null) {
            return 0;
        }
        String digits = raw.replaceFirst("^[+-]?0*", "");
        long magnitude = digits.isEmpty() ? 0 : digits.length() > 12 ? 2 * MAX_SCALE : Long.parseLong(digits);
        return raw.startsWith("-") ? -magnitude : magnitude;
    }

    /**
     * Il numero intero scritto in una qualsiasi forma valida ({@code 5}, {@code 5.0}, {@code 1e3}), o vuoto se non
     * è un numero o non è intero. I valori oltre i limiti di {@code int} diventano il limite, così il controllo
     * dell'intervallo del chiamante dà il messaggio giusto senza calcolare numeri enormi (per esempio
     * {@code 1e999999999}).
     */
    static Optional<Integer> parseWhole(String raw) {
        return parse(raw).flatMap(value -> {
            if (value.compareTo(INT_MAX) > 0) {
                return Optional.of(Integer.MAX_VALUE);
            }
            if (value.compareTo(INT_MIN) < 0) {
                return Optional.of(Integer.MIN_VALUE);
            }
            BigDecimal stripped = value.stripTrailingZeros();
            return stripped.scale() > 0 ? Optional.empty() : Optional.of(stripped.intValueExact());
        });
    }
}
