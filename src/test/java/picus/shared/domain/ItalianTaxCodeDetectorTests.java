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
            "RSSMRA85T10A562A",
            "RSSMRA80A01H501R",
            "RSSMRA85T10A56NH",
            "codice omocodia: rssmra85t10a56nh",
            "RSSMRA85T10A56NS"
    })
    void detectsPossibleFiscalCodesRegardlessOfCheckDigit(String text) {
        assertThat(ItalianTaxCodeDetector.containsPossibleFiscalCode(text)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "  ",
            "Nota operativa senza dati identificativi",
            "Raccordo settimanale con l'ambito sociale territoriale (pratica 2026-Q3-0042).",
            "ABC1234567890123",
            "RSSMRA85I10A562S"
    })
    void ignoresNormalOperationalTextWithoutFiscalCodePattern(String text) {
        assertThat(ItalianTaxCodeDetector.containsPossibleFiscalCode(text)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "RSSMRA85T10A562S",
            "rssmra85t10a562s",
            "RSSMRA80A01H501U",
            "RSSMRA85T10A56NH"
    })
    void validatesCompleteFormatAndCheckDigitForStructuredFields(String code) {
        assertThat(ItalianTaxCodeDetector.isValidFiscalCode(code)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "  ",
            "RSSMRA85T10A562A",
            "RSSMRA80A01H501R",
            "RSSMRA85T10A56NS",
            "ABC1234567890123"
    })
    void rejectsInvalidCheckDigitOrMalformedCodeInCompleteValidation(String code) {
        assertThat(ItalianTaxCodeDetector.isValidFiscalCode(code)).isFalse();
    }
}