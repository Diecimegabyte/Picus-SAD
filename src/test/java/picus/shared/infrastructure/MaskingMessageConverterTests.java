package picus.shared.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.LoggingEvent;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class MaskingMessageConverterTests {

    @Test
    void masksTaxCodesEmailsCredentialsTokensAndCrlf() {
        String raw = "Utente mario.rossi@ente.it CF RSSMRA85M01F839K con password=Segreto123! "
                + "token=abc-def-12345 Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.payload.sig\r\n"
                + "2026-12-07 INFO fake-injected-line";

        String masked = MaskingMessageConverter.mask(raw);

        assertThat(masked).doesNotContain("RSSMRA85M01F839K");
        assertThat(masked).contains("[CF_OSCURATO]");
        assertThat(masked).doesNotContain("mario.rossi@ente.it");
        assertThat(masked).contains("m***@ente.it");
        assertThat(masked).doesNotContain("Segreto123!");
        assertThat(masked).contains("password=[OSCURATO]");
        assertThat(masked).doesNotContain("abc-def-12345");
        assertThat(masked).contains("token=[OSCURATO]");
        assertThat(masked).doesNotContain("eyJhbGciOiJIUzI1NiJ9");
        assertThat(masked).contains("Bearer [OSCURATO]");
        assertThat(masked).doesNotContain("\r").doesNotContain("\n");
    }

    @Test
    void logbackConverterFormatsLoggingEventSafely() {
        MaskingMessageConverter converter = new MaskingMessageConverter();
        Logger logger = (Logger) LoggerFactory.getLogger(MaskingMessageConverterTests.class);
        LoggingEvent event = new LoggingEvent(
                MaskingMessageConverter.class.getName(),
                logger,
                Level.WARN,
                "Errore per account a@example.org con resetToken=xyz987654321",
                null,
                null);

        String converted = converter.convert(event);
        assertThat(converted).isEqualTo("Errore per account ***@example.org con resetToken=[OSCURATO]");
        assertThat(converter.convert(null)).isEmpty();
        assertThat(MaskingMessageConverter.mask(null)).isEmpty();
    }
}