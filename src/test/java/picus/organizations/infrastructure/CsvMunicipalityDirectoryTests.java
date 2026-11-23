package picus.organizations.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import picus.organizations.api.Municipality;
import picus.organizations.api.Province;

/** Dati dei comuni della Campania caricati dai CSV in {@code geo/} (US-01, mappa dell'offerta). */
class CsvMunicipalityDirectoryTests {

    private final CsvMunicipalityDirectory directory = new CsvMunicipalityDirectory();

    @Test
    void loadsAllCampaniaMunicipalitiesWithUniqueCodes() {
        assertThat(directory.all()).hasSize(550);
        assertThat(directory.all().stream().map(Municipality::code).collect(Collectors.toSet())).hasSize(550);
    }

    @Test
    void loadsTheFiveProvincesSortedByCode() {
        assertThat(directory.provinces()).hasSize(5);
        assertThat(directory.provinces()).extracting(Province::code).isSorted();
    }

    @Test
    void findsMunicipalityByCodeWithItsProvince() {
        Municipality napoli = directory.find("063049").orElseThrow();

        assertThat(napoli.name()).isEqualTo("Napoli");
        assertThat(napoli.provinceAcronym()).isEqualTo("NA");
        assertThat(napoli.provinceCode()).isEqualTo("063");
    }

    @Test
    void unknownOrBlankCodeFindsNothing() {
        assertThat(directory.find("999999")).isEmpty();
        assertThat(directory.find(" ")).isEmpty();
        assertThat(directory.find(null)).isEmpty();
    }

    @Test
    void findsMunicipalityByNameIgnoringCaseAndSpaces() {
        assertThat(directory.findByName("napoli")).map(Municipality::code).contains("063049");
        assertThat(directory.findByName(" Pozzuoli ")).map(Municipality::code).contains("063060");
        assertThat(directory.findByName("Comune demo")).isEmpty();
        assertThat(directory.findByName(" ")).isEmpty();
        assertThat(directory.findByName(null)).isEmpty();
    }

    @Test
    void adjacencyIsSymmetricAndFalseForNonNeighbours() {
        assertThat(directory.areAdjacent("063049", "063060")).isTrue();
        assertThat(directory.areAdjacent("063060", "063049")).isTrue();
        assertThat(directory.areAdjacent("063049", "065116")).isFalse();
        assertThat(directory.areAdjacent("063049", "063049")).isFalse();
        assertThat(directory.areAdjacent(null, "063049")).isFalse();
    }

    @Test
    void byProvinceGroupsEveryMunicipalityOnce() {
        Map<Province, List<Municipality>> grouped = directory.byProvince();

        assertThat(grouped).hasSize(5);
        assertThat(grouped.values().stream().mapToInt(List::size).sum()).isEqualTo(550);
    }
}
