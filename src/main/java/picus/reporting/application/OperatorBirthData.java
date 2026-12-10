package picus.reporting.application;

import java.time.LocalDate;
import picus.reporting.domain.BirthPlaceDirectory;
import picus.shared.domain.TaxCodeBirthData;

/**
 * Luogo e data di nascita dell'operatore ricavati dal codice fiscale per le viste di dettaglio della scheda (#174): la
 * scheda non li chiede e non li salva.
 *
 * <p>Una scheda inviata prima della #174 può avere un codice fiscale con il carattere di controllo sbagliato, perché
 * allora l'invio non lo controllava. Da quel codice non si ricava niente: la vista mostra che il codice va verificato
 * o rettificato invece di dati di nascita forse non veri.
 *
 * @param birthDate data di nascita, {@code null} se il codice fiscale manca o non è valido
 * @param birthPlace comune e provincia, «Stato estero (Z…)» o «Codice catastale …» se il comune non è nell'elenco;
 *                   {@code null} se il codice fiscale manca o non è valido
 * @param taxCodeToCheck {@code true} se la scheda ha un codice fiscale da cui luogo e data non si ricavano
 *                       (carattere di controllo sbagliato o data non plausibile): va verificato o rettificato
 */
public record OperatorBirthData(LocalDate birthDate, String birthPlace, boolean taxCodeToCheck) {

    /** Dati assenti: scheda senza codice fiscale o anonimizzata. */
    public static final OperatorBirthData NONE = new OperatorBirthData(null, null, false);

    /** Codice fiscale presente ma da verificare o rettificare: nessun dato di nascita. */
    public static final OperatorBirthData TAX_CODE_TO_CHECK = new OperatorBirthData(null, null, true);

    /** Dati ricavati da un codice fiscale valido. */
    public OperatorBirthData(LocalDate birthDate, String birthPlace) {
        this(birthDate, birthPlace, false);
    }

    /**
     * @param taxCode codice fiscale salvato nella scheda (può essere {@code null})
     * @param referenceDate data stabile della scheda (fine del trimestre) per il secolo dell'anno di nascita
     * @param places elenco dei comuni per codice catastale
     * @return dati di nascita; {@link #NONE} senza codice fiscale; {@link #TAX_CODE_TO_CHECK} se dal codice non si
     *         ricavano
     */
    public static OperatorBirthData of(String taxCode, LocalDate referenceDate, BirthPlaceDirectory places) {
        if (taxCode == null || taxCode.isBlank()) {
            return NONE;
        }
        return TaxCodeBirthData.from(taxCode, referenceDate)
                .map(data -> new OperatorBirthData(data.birthDate(), placeName(data.cadastralCode(), places)))
                .orElse(TAX_CODE_TO_CHECK);
    }

    private static String placeName(String cadastralCode, BirthPlaceDirectory places) {
        return places.placeOf(cadastralCode).orElseGet(() -> cadastralCode.startsWith("Z")
                ? "Stato estero (" + cadastralCode + ")"
                : "Codice catastale " + cadastralCode);
    }
}
