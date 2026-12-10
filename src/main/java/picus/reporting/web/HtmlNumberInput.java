package picus.reporting.web;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Valori dei campi {@code type="number"} come li invia il browser (#264). Il browser invia il testo scritto
 * dall'utente se è un "valid floating-point number" dell'HTML: oltre a {@code 5} anche {@code 5.0}, {@code .5},
 * {@code -0} e {@code 1e3}. Con {@code step="1"} li considera interi validi, quindi il server deve fare lo stesso.
 */
final class HtmlNumberInput {

    /** Sintassi HTML del "valid floating-point number". */
    private static final Pattern FLOATING_POINT = Pattern.compile("-?(?:\\d+|\\d*\\.\\d+)(?:[eE][+-]?\\d+)?");
    /**
     * Nessun valore delle schede si avvicina a 64 caratteri; il limite evita di far convertire a BigDecimal stringhe di
     * milioni di cifre.
     */
    private static final int MAX_LENGTH = 64;
    private static final BigDecimal INT_MIN = BigDecimal.valueOf(Integer.MIN_VALUE);
    private static final BigDecimal INT_MAX = BigDecimal.valueOf(Integer.MAX_VALUE);

    private HtmlNumberInput() {
    }

    /**
     * Il numero scritto, o vuoto se il browser non lo considererebbe un numero o se supera {@link #MAX_LENGTH}
     * caratteri.
     */
    static Optional<BigDecimal> parse(String raw) {
        if (raw == null || raw.length() > MAX_LENGTH || !FLOATING_POINT.matcher(raw).matches()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new BigDecimal(raw));
        } catch (NumberFormatException exponentTooLarge) {
            return Optional.empty();
        }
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
