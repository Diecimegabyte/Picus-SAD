package picus.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Luogo e data di nascita ricavati dal codice fiscale (#174). */
class TaxCodeBirthDataTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    @Test
    void readsDateAndCadastralCodeOfAMan() {
        assertThat(TaxCodeBirthData.from("RSSMRA85M01F839S", TODAY))
                .contains(new TaxCodeBirthData(LocalDate.of(1985, 8, 1), "F839"));
    }

    @Test
    void womenHaveFortyAddedToTheDayAndInputIsNormalized() {
        assertThat(TaxCodeBirthData.from("  spsgli88e54f839z ", TODAY))
                .contains(new TaxCodeBirthData(LocalDate.of(1988, 5, 14), "F839"));
    }

    @Test
    void omocodeLettersAreReadAsDigits() {
        // Giorno "0M" = 01, codice catastale "F83V" = F839.
        assertThat(TaxCodeBirthData.from("RSSMRA85M0MF83VZ", TODAY))
                .contains(new TaxCodeBirthData(LocalDate.of(1985, 8, 1), "F839"));
    }

    @Test
    void foreignCountryCodesAreKept() {
        assertThat(TaxCodeBirthData.from("RSSMRA85M01Z404N", TODAY))
                .map(TaxCodeBirthData::cadastralCode)
                .contains("Z404");
    }

    @Test
    void centuryIsTheMostRecentOneGivingAtLeastSixteenYears() {
        // Anno "05": nel 2026 un nato nel 2005 ha 21 anni.
        assertThat(TaxCodeBirthData.from("RSSMRA05A01F839J", TODAY))
                .map(TaxCodeBirthData::birthDate)
                .contains(LocalDate.of(2005, 1, 1));
        // Anno "15": un nato nel 2015 avrebbe 11 anni, quindi è del 1915.
        assertThat(TaxCodeBirthData.from("RSSMRA15A01F839I", TODAY))
                .map(TaxCodeBirthData::birthDate)
                .contains(LocalDate.of(1915, 1, 1));
        // Il giorno esatto del sedicesimo compleanno resta nel secolo più recente.
        assertThat(TaxCodeBirthData.from("RSSMRA10T08F839J", TODAY))
                .map(TaxCodeBirthData::birthDate)
                .contains(LocalDate.of(2010, 12, 8));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"123", "RSSMRA85B31F839D", "RSSMRA85M00F839S", "RSSMRA85M32F839S", "RSSMRA85M0OF839K"})
    void invalidFormatsOrImpossibleDatesGiveNothing(String taxCode) {
        assertThat(TaxCodeBirthData.from(taxCode, TODAY)).isEmpty();
    }
}
