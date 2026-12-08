package picus.shared.infrastructure;

import ch.qos.logback.classic.pattern.ClassicConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converter Logback che oscura dati personali, credenziali e token nei messaggi di log (#176, QS-03)
 * e neutralizza caratteri di nuova riga per prevenire attacchi di log injection.
 */
public class MaskingMessageConverter extends ClassicConverter {

    private static final Pattern TAX_CODE_PATTERN = Pattern.compile(
            "(?<![A-Za-z0-9])[A-Za-z]{6}[0-9LMNPQRSTUVlmnpqrstuv]{2}[ABCDEHLMPRSTabcdehlmprst]"
                    + "[0-9LMNPQRSTUVlmnpqrstuv]{2}[A-Za-z][0-9LMNPQRSTUVlmnpqrstuv]{3}[A-Za-z](?![A-Za-z0-9])");

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "(?<![A-Za-z0-9._%+-])([A-Za-z0-9._%+-]+)@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})(?![A-Za-z0-9.-])");

    private static final Pattern SENSITIVE_KV_PATTERN = Pattern.compile(
            "(?i)([\"']?\\b(?:password|newPassword|confirmPassword|currentPassword|token|resetToken|secret|apiKey|api_key|cookie|set-cookie|jsessionid|csrf|_csrf)\\b[\"']?\\s*[:=]\\s*)"
                    + "(?:\"(?:\\\\.|[^\"\\\\])*+(?:\"|$)|'(?:\\\\.|[^'\\\\])*+(?:'|$)|[^\\s,;\\]}\"'&]+)");

    private static final Pattern BEARER_PATTERN = Pattern.compile(
            "(?i)\\b(Bearer)\\s+([A-Za-z0-9._~+/=-]+)");

    @Override
    public String convert(ILoggingEvent event) {
        if (event == null) {
            return "";
        }
        return mask(event.getFormattedMessage());
    }

    /**
     * Oscura codici fiscali, indirizzi email, credenziali/token e sequenze CRLF.
     *
     * @param message messaggio originale
     * @return messaggio sanitizzato sicuro per la scrittura su log
     */
    public static String mask(String message) {
        if (message == null || message.isEmpty()) {
            return "";
        }
        String sanitized = message.replace('\r', '_').replace('\n', '_');
        sanitized = TAX_CODE_PATTERN.matcher(sanitized).replaceAll("[CF_OSCURATO]");
        sanitized = BEARER_PATTERN.matcher(sanitized).replaceAll("$1 [OSCURATO]");
        sanitized = maskSensitiveKeyValues(sanitized);
        sanitized = maskEmails(sanitized);
        return sanitized;
    }

    private static String maskSensitiveKeyValues(String input) {
        Matcher matcher = SENSITIVE_KV_PATTERN.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String fullMatch = matcher.group(0);
            String prefix = matcher.group(1);
            String rawValue = fullMatch.substring(prefix.length());
            String maskedValue;
            if (rawValue.startsWith("\"")) {
                maskedValue = "\"[OSCURATO]\"";
            } else if (rawValue.startsWith("'")) {
                maskedValue = "'[OSCURATO]'";
            } else {
                maskedValue = "[OSCURATO]";
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(prefix + maskedValue));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String maskEmails(String input) {
        Matcher matcher = EMAIL_PATTERN.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String local = matcher.group(1);
            String domain = matcher.group(2);
            String maskedLocal = local.length() <= 1 ? "***" : local.charAt(0) + "***";
            matcher.appendReplacement(sb, Matcher.quoteReplacement(maskedLocal + "@" + domain));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}