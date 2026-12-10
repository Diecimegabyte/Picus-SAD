package picus.reporting.domain;

import java.util.Optional;

/** Nomi dei comuni italiani per codice catastale, per mostrare il luogo di nascita ricavato dal codice fiscale (#174). */
public interface BirthPlaceDirectory {

    /**
     * @param cadastralCode codice catastale (es. {@code F839})
     * @return nome e sigla della provincia (es. {@code Napoli (NA)}), oppure vuoto se il comune non è nell'elenco
     */
    Optional<String> placeOf(String cadastralCode);
}
