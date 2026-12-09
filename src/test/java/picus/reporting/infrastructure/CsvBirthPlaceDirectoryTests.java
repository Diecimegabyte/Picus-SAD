package picus.reporting.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Elenco Istat SITUAS dei codici catastali usato per il luogo di nascita (#174). */
class CsvBirthPlaceDirectoryTests {

    private final CsvBirthPlaceDirectory directory = new CsvBirthPlaceDirectory();

    @Test
    void findsCurrentMunicipalitiesAcrossItalyWithProvince() {
        assertThat(directory.placeOf("F839")).contains("Napoli (NA)");
        assertThat(directory.placeOf("H501")).contains("Roma (RM)");
        assertThat(directory.placeOf(" f205 ")).contains("Milano (MI)");
        assertThat(directory.placeOf("H703")).contains("Salerno (SA)");
    }

    @Test
    void findsMunicipalitiesCreatedByRecentMergers() {
        // Castegnero e Nanto fusi il 21/02/2026: un elenco precedente non conosce il nuovo codice.
        assertThat(directory.placeOf("M439")).contains("Castegnero Nanto (VI)");
    }

    @Test
    void findsSuppressedMunicipalitiesWithTheYearOfSuppression() {
        // Chi è nato a Nanto prima della fusione ha F838 nel codice fiscale.
        assertThat(directory.placeOf("F838")).contains("Nanto (VI), comune soppresso nel 2026");
        assertThat(directory.placeOf("C056")).contains("Castegnero (VI), comune soppresso nel 2026");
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
