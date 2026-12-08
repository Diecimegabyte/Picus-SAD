package picus.reporting.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Elenco ISTAT dei codici catastali usato per il luogo di nascita (#174). */
class CsvBirthPlaceDirectoryTests {

    private final CsvBirthPlaceDirectory directory = new CsvBirthPlaceDirectory();

    @Test
    void findsMunicipalitiesAcrossItalyWithProvince() {
        assertThat(directory.placeOf("F839")).contains("Napoli (NA)");
        assertThat(directory.placeOf("H501")).contains("Roma (RM)");
        assertThat(directory.placeOf(" f205 ")).contains("Milano (MI)");
        assertThat(directory.placeOf("H703")).contains("Salerno (SA)");
    }

    @Test
    void keepsAccentsOfTheOfficialNames() {
        assertThat(directory.placeOf("D704")).hasValueSatisfying(place -> assertThat(place).startsWith("Forlì"));
    }

    @Test
    void unknownOrForeignCodesAreNotFound() {
        assertThat(directory.placeOf("Z404")).isEmpty();
        assertThat(directory.placeOf("X999")).isEmpty();
        assertThat(directory.placeOf(null)).isEmpty();
    }
}
