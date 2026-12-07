package picus.shared.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.LoggingEvent;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class MaskingMessageConverterTests {

    @Test
    void masksTaxCodesEmailsCredentialsTokensJsonAndCrlf() {
        String raw = "Utente mario.rossi@ente.it CF RSSMRA85M01F839K con password=Segreto123! "
                + "{\"newPassword\": \"NuovaPass99!\", \"api_key\":\"key-999\"} "
                + "token=abc-def-12345 Cookie: JSESSIONID=xyz-session Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.payload.sig\r\n"
                + "2026-12-07 INFO fake-injected-line";

        String masked = MaskingMessageConverter.mask(raw);

        assertThat(masked).doesNotContain("RSSMRA85M01F839K");
        assertThat(masked).contains("[CF_OSCURATO]");
        assertThat(masked).doesNotContain("mario.rossi@ente.it");
        assertThat(masked).contains("m***@ente.it");
        assertThat(masked).doesNotContain("Segreto123!");
        assertThat(masked).contains("password=[OSCURATO]");
        assertThat(masked).doesNotContain("NuovaPass99!");
        assertThat(masked).contains("\"newPassword\": \"[OSCURATO]\"");
        assertThat(masked).doesNotContain("key-999");
        assertThat(masked).contains("\"api_key\":\"[OSCURATO]\"");
        assertThat(masked).doesNotContain("xyz-session");
        assertThat(masked).doesNotContain("abc-def-12345");
        assertThat(masked).contains("token=[OSCURATO]");
        assertThat(masked).doesNotContain("eyJhbGciOiJIUzI1NiJ9");
        assertThat(masked).contains("Bearer [OSCURATO]");
        assertThat(masked).doesNotContain("\r").doesNotContain("\n");
    }

    @Test
    void masksQuotedPassphrasesWithSpacesSeparatorsAndJsonEscapes() {
        String jsonPayload = "{\"newPassword\": \"Passphrase molto lunga con spazi, virgole; e \\\"virgolette\\\" interne!\", "
                + "\"secret\": 'altro segreto delimitato con spazi e \\'escape\\'', "
                + "\"api_key\": \"chiave-normale\"}";

        String masked = MaskingMessageConverter.mask(jsonPayload);

        assertThat(masked)
                .isEqualTo("{\"newPassword\": \"[OSCURATO]\", \"secret\": '[OSCURATO]', \"api_key\": \"[OSCURATO]\"}")
                .doesNotContain("Passphrase")
                .doesNotContain("molto lunga")
                .doesNotContain("virgolette")
                .doesNotContain("altro segreto")
                .doesNotContain("chiave-normale");
    }

    @Test
    void logbackConvertersFormatEventsAndThrowablesSafely() {
        MaskingMessageConverter converter = new MaskingMessageConverter();
        Logger logger = (Logger) LoggerFactory.getLogger(MaskingMessageConverterTests.class);
        IllegalArgumentException cause = new IllegalArgumentException(
                "Errore su CF RSSMRA85M01F839K e {\"password\": \"passphrase segreta con spazi e \\\"quote\\\"\"}\r\n"
                        + "2026-12-07 INFO forged-stack-line");
        RuntimeException wrapper = new RuntimeException("Utente mario.rossi@ente.it con resetToken=xyz987654321", cause);
        LoggingEvent event = new LoggingEvent(
                MaskingMessageConverter.class.getName(),
                logger,
                Level.WARN,
                "Errore per account a@example.org con resetToken=xyz987654321",
                wrapper,
                null);

        String converted = converter.convert(event);
        assertThat(converted).isEqualTo("Errore per account ***@example.org con resetToken=[OSCURATO]");
        assertThat(converter.convert(null)).isEmpty();
        assertThat(MaskingMessageConverter.mask(null)).isEmpty();

        MaskingThrowableProxyConverter throwableConverter = new MaskingThrowableProxyConverter();
        throwableConverter.start();
        String maskedTrace = throwableConverter.convert(event);
        throwableConverter.stop();

        assertThat(maskedTrace)
                .doesNotContain("mario.rossi@ente.it")
                .doesNotContain("RSSMRA85M01F839K")
                .doesNotContain("xyz987654321")
                .doesNotContain("passphrase segreta")
                .contains("m***@ente.it")
                .contains("[CF_OSCURATO]")
                .contains("resetToken=[OSCURATO]")
                .contains("{\"password\": \"[OSCURATO]\"}")
                .contains(System.lineSeparator());

        String[] traceLines = maskedTrace.split("\\R");
        assertThat(traceLines)
                .noneMatch(line -> line.startsWith("2026-12-07 INFO forged-stack-line"))
                .anyMatch(line -> line.startsWith("Caused by: java.lang.IllegalArgumentException: Errore su CF [CF_OSCURATO]")
                        && line.contains("2026-12-07 INFO forged-stack-line"));
    }
}