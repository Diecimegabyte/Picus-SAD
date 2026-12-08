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
 * <p>Il codice fiscale ha l'anno su due cifre. Si sceglie il secolo più recente che dà una persona di almeno
 * {@value #MIN_AGE_YEARS} anni alla data di riferimento, l'età minima per lavorare in Italia.
 *
 * @param birthDate data di nascita
 * @param cadastralCode codice catastale del comune italiano o dello Stato estero di nascita (es. {@code F839})
 */
public record TaxCodeBirthData(LocalDate birthDate, String cadastralCode) {

    /** Età minima usata per scegliere il secolo dell'anno di nascita. */
    public static final int MIN_AGE_YEARS = 16;

    private static final String MONTH_LETTERS = "ABCDEHLMPRST";
    private static final String OMOCODE_LETTERS = "LMNPQRSTUV";
    private static final int FEMALE_DAY_OFFSET = 40;

    public TaxCodeBirthData {
        Objects.requireNonNull(birthDate, "La data di nascita è obbligatoria");
        Objects.requireNonNull(cadastralCode, "Il codice catastale è obbligatorio");
    }

    /**
     * Ricava data e luogo di nascita da un codice fiscale con formato valido.
     *
     * @param taxCode codice fiscale (anche minuscolo o con spazi attorno; può essere {@code null})
     * @param today data di riferimento per scegliere il secolo
     * @return i dati di nascita, oppure vuoto se il formato non è valido o la data non esiste (es. 31 febbraio)
     */
    public static Optional<TaxCodeBirthData> from(String taxCode, LocalDate today) {
        Objects.requireNonNull(today, "La data di riferimento è obbligatoria");
        if (!ItalianTaxCodeDetector.matchesSyntax(taxCode)) {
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
        try {
            LocalDate latestAllowed = today.minusYears(MIN_AGE_YEARS);
            LocalDate birthDate = LocalDate.of(2000 + yearOfCentury, month, day);
            if (birthDate.isAfter(latestAllowed)) {
                birthDate = LocalDate.of(1900 + yearOfCentury, month, day);
            }
            return Optional.of(new TaxCodeBirthData(birthDate, cadastralCode));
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
