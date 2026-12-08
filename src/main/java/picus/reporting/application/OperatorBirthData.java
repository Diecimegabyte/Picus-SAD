package picus.reporting.application;

import java.time.LocalDate;
import picus.reporting.domain.BirthPlaceDirectory;
import picus.shared.domain.TaxCodeBirthData;

/**
 * Luogo e data di nascita dell'operatore ricavati dal codice fiscale per le viste di dettaglio della scheda (#174): la
 * scheda non li chiede e non li salva.
 *
 * @param birthDate data di nascita, {@code null} se il codice fiscale manca o non è valido
 * @param birthPlace comune e provincia, «Stato estero (Z…)» o «Codice catastale …» se il comune non è nell'elenco;
 *                   {@code null} se il codice fiscale manca o non è valido
 */
public record OperatorBirthData(LocalDate birthDate, String birthPlace) {

    /** Dati assenti: scheda senza codice fiscale o anonimizzata. */
    public static final OperatorBirthData NONE = new OperatorBirthData(null, null);

    /**
     * @param taxCode codice fiscale salvato nella scheda (può essere {@code null})
     * @param referenceDate data stabile della scheda (fine del trimestre) per il secolo dell'anno di nascita
     * @param places elenco dei comuni per codice catastale
     * @return dati di nascita, oppure {@link #NONE}
     */
    public static OperatorBirthData of(String taxCode, LocalDate referenceDate, BirthPlaceDirectory places) {
        return TaxCodeBirthData.from(taxCode, referenceDate)
                .map(data -> new OperatorBirthData(data.birthDate(), placeName(data.cadastralCode(), places)))
                .orElse(NONE);
    }

    private static String placeName(String cadastralCode, BirthPlaceDirectory places) {
        return places.placeOf(cadastralCode).orElseGet(() -> cadastralCode.startsWith("Z")
                ? "Stato estero (" + cadastralCode + ")"
                : "Codice catastale " + cadastralCode);
    }
}
