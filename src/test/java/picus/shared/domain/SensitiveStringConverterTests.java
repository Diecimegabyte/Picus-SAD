package picus.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class SensitiveStringConverterTests {

    private final SensitiveStringConverter converter = new SensitiveStringConverter();

    @AfterEach
    void restoreKey() {
        SensitiveStringConverter.resetDefaultKey();
    }

    @Test
    void encryptsAndDecryptsRoundTripWithRandomizedIv() {
        String plain = "RSSMRA85M01F839S";

        String cipher1 = converter.convertToDatabaseColumn(plain);
        String cipher2 = converter.convertToDatabaseColumn(plain);

        assertThat(cipher1).startsWith(SensitiveStringConverter.CIPHER_PREFIX);
        assertThat(cipher1).doesNotContain(plain);
        assertThat(cipher1).isNotEqualTo(cipher2);
        assertThat(converter.convertToEntityAttribute(cipher1)).isEqualTo(plain);
        assertThat(converter.convertToEntityAttribute(cipher2)).isEqualTo(plain);
    }

    @Test
    void handlesNullAndLegacyPlaintextValues() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
        assertThat(converter.convertToEntityAttribute("VALORE_LEGACY_IN_CHIARO"))
                .isEqualTo("VALORE_LEGACY_IN_CHIARO");
    }

    @Test
    void encryptsPlaintextValuesThatStartWithCipherPrefix() {
        String literalPrefixPlaintext = SensitiveStringConverter.CIPHER_PREFIX + "valore-utente-letterale";

        String encrypted = converter.convertToDatabaseColumn(literalPrefixPlaintext);

        assertThat(encrypted).startsWith(SensitiveStringConverter.CIPHER_PREFIX);
        assertThat(encrypted).isNotEqualTo(literalPrefixPlaintext);
        assertThat(encrypted).doesNotContain("valore-utente-letterale");
        assertThat(converter.convertToEntityAttribute(encrypted)).isEqualTo(literalPrefixPlaintext);
    }

    @Test
    void detectsTamperedCiphertextOrWrongKey() {
        String encrypted = converter.convertToDatabaseColumn("Giulia Esposito");
        String tampered = encrypted.substring(0, encrypted.length() - 4) + "AAAA";

        assertThatThrownBy(() -> converter.convertToEntityAttribute(tampered))
                .isInstanceOf(IllegalStateException.class);

        String otherKeyBase64 = Base64.getEncoder().encodeToString(new byte[32]);
        SensitiveStringConverter.configureKeyBase64(otherKeyBase64, true);

        assertThatThrownBy(() -> converter.convertToEntityAttribute(encrypted))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsInvalidKeyConfiguration() {
        assertThatThrownBy(() -> SensitiveStringConverter.configureKeyBase64(null, false))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> SensitiveStringConverter.configureKeyBase64("not-valid-base64!", false))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> SensitiveStringConverter.configureKeyBase64(
                Base64.getEncoder().encodeToString(new byte[16]), false))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> SensitiveStringConverter.configureKeyBase64(
                SensitiveStringConverter.DEFAULT_DEMO_KEY_BASE64, true))
                .isInstanceOf(IllegalStateException.class);
    }
}