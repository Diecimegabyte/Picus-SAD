package picus.requests.application;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class RequestReferenceTests {
    @Test void minimumFiveDigitsWithoutTruncatingLargerNumbers() {
        assertThat(RequestReference.format(1L)).isEqualTo("Richiesta 00001");
        assertThat(RequestReference.format(100000L)).isEqualTo("Richiesta 100000");
        assertThat(RequestReference.format(Long.MAX_VALUE)).isEqualTo("Richiesta 9223372036854775807");
        assertThat(RequestReference.format(null)).isEqualTo("Richiesta");
    }
}
