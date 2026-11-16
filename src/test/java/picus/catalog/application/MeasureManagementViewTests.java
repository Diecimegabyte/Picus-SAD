package picus.catalog.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MeasureManagementViewTests {

    @Test
    void lastModifiedLabelShowsRomeDateAndMinute() {
        var view = new MeasureManagementView(UUID.randomUUID(), "Nome", "", "Ministeriale", true,
            Instant.parse("2026-11-10T08:05:00Z"), "operatore-banco");

        assertThat(view.lastModifiedLabel()).isEqualTo("10/11/2026 09:05");
    }

    @Test
    void lastModifiedLabelIsEmptyWithoutModificationDate() {
        var view = new MeasureManagementView(UUID.randomUUID(), "Nome", "", "Ministeriale", true, null, null);

        assertThat(view.lastModifiedLabel()).isEmpty();
    }
}
