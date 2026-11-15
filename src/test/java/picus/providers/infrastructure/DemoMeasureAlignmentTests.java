package picus.providers.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import picus.requests.application.DemoRequestReferences;

class DemoMeasureAlignmentTests {
    @Test void demoMeasureIsTheSameInProvidersAndRequests() {
        assertThat(DemoProvidersInitializer.DEMO_MEASURE_ID).isEqualTo(DemoRequestReferences.MEASURE_ID);
    }
}
