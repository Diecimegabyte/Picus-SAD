package picus.reporting.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import org.springframework.stereotype.Component;
import picus.reporting.domain.BirthPlaceDirectory;

/**
 * Ricava luogo e data di nascita dal codice fiscale della scheda (#174). Usato dalle pagine della scheda
 * ({@code @operatorBirthData}) e dal CSV degli operatori, così i due dati non si chiedono né si salvano.
 */
@Component("operatorBirthData")
public class OperatorBirthDataResolver {

    private static final ZoneId ROME_ZONE = ZoneId.of("Europe/Rome");

    private final BirthPlaceDirectory places;
    private final Clock clock;

    public OperatorBirthDataResolver(BirthPlaceDirectory places, Clock clock) {
        this.places = Objects.requireNonNull(places, "Elenco dei comuni obbligatorio");
        this.clock = Objects.requireNonNull(clock, "Il clock è obbligatorio");
    }

    /**
     * @param taxCode codice fiscale della scheda (può essere {@code null})
     * @return luogo e data di nascita, oppure {@link OperatorBirthData#NONE}
     */
    public OperatorBirthData of(String taxCode) {
        return OperatorBirthData.of(taxCode, LocalDate.ofInstant(clock.instant(), ROME_ZONE), places);
    }
}
