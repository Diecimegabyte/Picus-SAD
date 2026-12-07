package picus.shared.infrastructure;

import ch.qos.logback.classic.pattern.ThrowableProxyConverter;
import ch.qos.logback.classic.spi.IThrowableProxy;

/**
 * Converter Logback per eccezioni e stack trace che applica {@link MaskingMessageConverter#mask(String)}
 * riga per riga, preservando i ritorni a capo dello stack trace ed evitando l'esposizione di PII o token (#176).
 */
public class MaskingThrowableProxyConverter extends ThrowableProxyConverter {

    @Override
    protected String throwableProxyToString(IThrowableProxy tp) {
        String raw = super.throwableProxyToString(tp);
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String[] lines = raw.split("\\R", -1);
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                sb.append(System.lineSeparator());
            }
            sb.append(MaskingMessageConverter.mask(lines[i]));
        }
        return sb.toString();
    }
}