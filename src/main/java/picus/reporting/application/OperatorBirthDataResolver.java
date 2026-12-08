package picus.reporting.application;

import java.time.LocalDate;
import java.util.Objects;
import org.springframework.stereotype.Component;
import picus.reporting.domain.BirthPlaceDirectory;

/**
 * Ricava luogo e data di nascita dal codice fiscale della scheda (#174), così i due dati non si chiedono né si
 * salvano. Lo usano i servizi che preparano le viste di dettaglio della scheda: i template ricevono i dati già
 * calcolati e si limitano a formattarli.
 */
@Component
public class OperatorBirthDataResolver {

    private final BirthPlaceDirectory places;

    public OperatorBirthDataResolver(BirthPlaceDirectory places) {
        this.places = Objects.requireNonNull(places, "Elenco dei comuni obbligatorio");
    }

    /**
     * @param taxCode codice fiscale della scheda (può essere {@code null})
     * @param referenceDate data stabile della scheda, la fine del suo trimestre
     * @return luogo e data di nascita, {@link OperatorBirthData#NONE} senza codice fiscale o
     *         {@link OperatorBirthData#TAX_CODE_TO_CHECK} se dal codice non si ricavano
     */
    public OperatorBirthData of(String taxCode, LocalDate referenceDate) {
        return OperatorBirthData.of(taxCode, referenceDate, places);
    }
}
