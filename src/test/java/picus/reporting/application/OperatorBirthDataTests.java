package picus.reporting.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import picus.reporting.domain.BirthPlaceDirectory;

/** Luogo e data di nascita mostrati e esportati a partire dal solo codice fiscale (#174). */
class OperatorBirthDataTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private static final BirthPlaceDirectory PLACES = code -> Optional.ofNullable(Map.of("F839", "Napoli (NA)").get(code));

    @Test
    void knownMunicipalityShowsNameAndProvince() {
        assertThat(OperatorBirthData.of("RSSMRA85M01F839S", TODAY, PLACES))
                .isEqualTo(new OperatorBirthData(LocalDate.of(1985, 8, 1), "Napoli (NA)"));
    }

    @Test
    void foreignCountryAndUnknownMunicipalityShowTheCode() {
        assertThat(OperatorBirthData.of("RSSMRA85M01Z404N", TODAY, PLACES).birthPlace()).isEqualTo("Stato estero (Z404)");
        assertThat(OperatorBirthData.of("RSSMRA85M01A001X", TODAY, PLACES).birthPlace())
                .isEqualTo("Codice catastale A001");
    }

    @Test
    void missingTaxCodeGivesNothing() {
        assertThat(OperatorBirthData.of(null, TODAY, PLACES)).isEqualTo(OperatorBirthData.NONE);
        assertThat(OperatorBirthData.of("  ", TODAY, PLACES)).isEqualTo(OperatorBirthData.NONE);
    }

    @Test
    void invalidTaxCodeIsMarkedToCheckInsteadOfGivingBirthData() {
        // RSSMRA85M01F839K: formato giusto, carattere di controllo sbagliato (quello giusto è S).
        assertThat(OperatorBirthData.of("RSSMRA85M01F839K", TODAY, PLACES))
                .isEqualTo(OperatorBirthData.TAX_CODE_TO_CHECK);
        assertThat(OperatorBirthData.of("CF_NON_VALIDO", TODAY, PLACES))
                .isEqualTo(OperatorBirthData.TAX_CODE_TO_CHECK);
    }
}
