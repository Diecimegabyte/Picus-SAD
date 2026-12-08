package picus.shared.domain;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Data di nascita e codice catastale del luogo di nascita ricavati da un codice fiscale italiano (#174).
 *
 * <p>La scheda trimestrale chiede solo il codice fiscale: luogo e data di nascita si ricavano da lì quando servono,
 * invece di essere chiesti e salvati una seconda volta (minimizzazione, art. 5.1.c GDPR). Gestisce le omocodie.
 *
 * <p>Il codice fiscale ha l'anno su due cifre. Si sceglie il secolo che dà un'età plausibile per un operatore alla
 * data di riferimento: almeno {@value #MIN_AGE_YEARS} anni (età minima per lavorare in Italia) e al più
 * {@value #MAX_AGE_YEARS}. La finestra è più corta di un secolo, quindi al più un secolo va bene e non ci sono casi
 * ambigui. Se nessun secolo va bene, la data non si ricava.
 *
 * <p>La data di riferimento deve essere stabile per la scheda (la fine del suo trimestre), non la data di oggi:
 * così la stessa scheda riletta in giorni diversi dà sempre la stessa data di nascita.
 *
 * @param birthDate data di nascita
 * @param cadastralCode codice catastale del comune italiano o dello Stato estero di nascita (es. {@code F839})
 */
public record TaxCodeBirthData(LocalDate birthDate, String cadastralCode) {

    /** Età minima usata per scegliere il secolo dell'anno di nascita. */
    public static final int MIN_AGE_YEARS = 16;

    /** Età massima plausibile per un operatore; con la minima, lascia passare un solo secolo. */
    public static final int MAX_AGE_YEARS = 100;

    private static final String MONTH_LETTERS = "ABCDEHLMPRST";
    private static final String OMOCODE_LETTERS = "LMNPQRSTUV";
    private static final int FEMALE_DAY_OFFSET = 40;

    public TaxCodeBirthData {
        Objects.requireNonNull(birthDate, "La data di nascita è obbligatoria");
        Objects.requireNonNull(cadastralCode, "Il codice catastale è obbligatorio");
    }

    /**
     * Ricava data e luogo di nascita da un codice fiscale valido, carattere di controllo compreso. Se il carattere di
     * controllo è sbagliato, anche uno degli altri caratteri può esserlo: i dati ricavati potrebbero non essere veri,
     * quindi non si ricava niente.
     *
     * @param taxCode codice fiscale (anche minuscolo o con spazi attorno; può essere {@code null})
     * @param referenceDate data di riferimento stabile per scegliere il secolo (fine del trimestre della scheda)
     * @return i dati di nascita, oppure vuoto se il formato o il carattere di controllo non sono validi, la data non
     *         esiste (es. 31 febbraio) o nessun secolo dà un'età tra {@value #MIN_AGE_YEARS} e
     *         {@value #MAX_AGE_YEARS} anni
     */
    public static Optional<TaxCodeBirthData> from(String taxCode, LocalDate referenceDate) {
        Objects.requireNonNull(referenceDate, "La data di riferimento è obbligatoria");
        if (!ItalianTaxCodeDetector.isValidFiscalCode(taxCode)) {
            return Optional.empty();
        }
        String code = taxCode.trim().toUpperCase(Locale.ROOT);
        int yearOfCentury = digits(code, 6, 8);
        int month = MONTH_LETTERS.indexOf(code.charAt(8)) + 1;
        int day = digits(code, 9, 11);
        if (day > FEMALE_DAY_OFFSET) {
            day -= FEMALE_DAY_OFFSET;
        }
        String cadastralCode = code.charAt(11) + String.valueOf(digits(code, 12, 15) + 1000).substring(1);
        LocalDate youngest = referenceDate.minusYears(MIN_AGE_YEARS);
        LocalDate oldest = referenceDate.minusYears(MAX_AGE_YEARS + 1L);
        for (int century = referenceDate.getYear() / 100 * 100; century >= oldest.getYear() / 100 * 100;
                century -= 100) {
            Optional<LocalDate> plausible = dateOf(century + yearOfCentury, month, day)
                    .filter(birthDate -> !birthDate.isAfter(youngest) && birthDate.isAfter(oldest));
            if (plausible.isPresent()) {
                return Optional.of(new TaxCodeBirthData(plausible.get(), cadastralCode));
            }
        }
        return Optional.empty();
    }

    private static Optional<LocalDate> dateOf(int year, int month, int day) {
        try {
            return Optional.of(LocalDate.of(year, month, day));
        } catch (DateTimeException invalidDate) {
            return Optional.empty();
        }
    }

    /** Legge le cifre in {@code [from, to)} sostituendo le lettere di omocodia. */
    private static int digits(String code, int from, int to) {
        int value = 0;
        for (int i = from; i < to; i++) {
            char c = code.charAt(i);
            int digit = Character.isDigit(c) ? c - '0' : OMOCODE_LETTERS.indexOf(c);
            value = value * 10 + digit;
        }
        return value;
    }
}
