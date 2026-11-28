package picus.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ItalianTaxCodeDetectorTests {

    @ParameterizedTest
    @ValueSource(strings = {
            "RSSMRA85T10A562S",
            "rssmra85t10a562s",
            "CF RSSMRA85T10A562S",
            "codice: RSSMRA85T10A562S",
            "rssmra85t10a562s CF",
            "Assistito RSSMRA80A01H501U in carico",
            "RSSMRA85T10A56NH",
            "codice omocodia: rssmra85t10a56nh"
    })
    void detectsValidFiscalCodeInFreeText(String text) {
        assertThat(ItalianTaxCodeDetector.containsFiscalCode(text)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "  ",
            "Nota operativa senza dati identificativi",
            "RSSMRA85T10A562A",
            "RSSMRA80A01H501R",
            "RSSMRA85T10A56NS",
            "ABC1234567890123"
    })
    void ignoresTextWithoutValidFiscalCode(String text) {
        assertThat(ItalianTaxCodeDetector.containsFiscalCode(text)).isFalse();
    }
}
