package picus.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ItalianTaxCodeDetectorTests {

    @ParameterizedTest
    @ValueSource(strings = {
            "RSSMRA85T10A562S",
            "CF RSSMRA85T10A562S",
            "codice: RSSMRA85T10A562S",
            "rssmra85t10a562s CF",
            "Assistito RSSMRA80A01H501U in carico"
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
            "ABC1234567890123"
    })
    void ignoresTextWithoutValidFiscalCode(String text) {
        assertThat(ItalianTaxCodeDetector.containsFiscalCode(text)).isFalse();
    }

    @Test
    void detectsValidOmocodiaFiscalCode() {
        String base = "RSSMRA85T1LA562";
        int[] oddLetters = {1, 0, 5, 7, 9, 13, 15, 17, 19, 21, 2, 4, 18, 20, 11, 3, 6, 8, 12, 14, 16, 10, 22, 25, 24, 23};
        int[] oddDigits = {1, 0, 5, 7, 9, 13, 15, 17, 19, 21};
        int sum = 0;
        for (int i = 0; i < 15; i++) {
            char c = base.charAt(i);
            boolean digit = Character.isDigit(c);
            sum += i % 2 == 0 ? (digit ? oddDigits[c - '0'] : oddLetters[c - 'A']) : (digit ? c - '0' : c - 'A');
        }
        String code = base + (char) ('A' + sum % 26);

        assertThat(ItalianTaxCodeDetector.hasValidChecksum(code)).isTrue();
        assertThat(ItalianTaxCodeDetector.containsFiscalCode("codice: " + code)).isTrue();
    }
}