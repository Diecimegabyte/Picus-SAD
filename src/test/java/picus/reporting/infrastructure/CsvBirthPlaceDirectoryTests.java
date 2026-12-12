package picus.reporting.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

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

    @Test
    void fileStartingWithADataRowIsRejectedInsteadOfLosingTheFirstMunicipality() {
        ByteArrayResource withoutHeader = csv("A001;Abano Terme;PD;\nF839;Napoli;NA;\n");

        assertThatThrownBy(() -> new CsvBirthPlaceDirectory(withoutHeader))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining(CsvBirthPlaceDirectory.HEADER);
    }

    @Test
    void emptyFileIsRejected() {
        assertThatThrownBy(() -> new CsvBirthPlaceDirectory(csv("")))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void documentedHeaderKeepsEveryDataRow() {
        CsvBirthPlaceDirectory small = new CsvBirthPlaceDirectory(
            csv(CsvBirthPlaceDirectory.HEADER + "\nA001;Abano Terme;PD;\n"));

        assertThat(small.placeOf("A001")).contains("Abano Terme (PD)");
    }

    private static ByteArrayResource csv(String content) {
        return new ByteArrayResource(content.getBytes(StandardCharsets.UTF_8));
    }
}
