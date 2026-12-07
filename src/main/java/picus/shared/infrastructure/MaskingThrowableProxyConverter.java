package picus.shared.infrastructure;

import ch.qos.logback.classic.pattern.ThrowableProxyConverter;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.StackTraceElementProxy;

/**
 * Converter Logback per eccezioni e stack trace che sanitizza ricorsivamente i messaggi di ogni
 * {@link IThrowableProxy} (incluse cause ed eccezioni soppresse) tramite
 * {@link MaskingMessageConverter#mask(String)} prima di formattare lo stack trace, impedendo
 * l'esposizione di PII/token e la log injection tramite messaggi eccezione multilinea (#176).
 */
public class MaskingThrowableProxyConverter extends ThrowableProxyConverter {

    @Override
    protected String throwableProxyToString(IThrowableProxy tp) {
        if (tp == null) {
            return "";
        }
        String raw = super.throwableProxyToString(new SanitizedThrowableProxy(tp));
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

    private static final class SanitizedThrowableProxy implements IThrowableProxy {

        private final IThrowableProxy delegate;

        private SanitizedThrowableProxy(IThrowableProxy delegate) {
            this.delegate = delegate;
        }

        @Override
        public String getMessage() {
            String message = delegate.getMessage();
            return message == null ? null : MaskingMessageConverter.mask(message);
        }

        @Override
        public String getClassName() {
            return delegate.getClassName();
        }

        @Override
        public StackTraceElementProxy[] getStackTraceElementProxyArray() {
            return delegate.getStackTraceElementProxyArray();
        }

        @Override
        public int getCommonFrames() {
            return delegate.getCommonFrames();
        }

        @Override
        public IThrowableProxy getCause() {
            IThrowableProxy cause = delegate.getCause();
            return cause == null ? null : new SanitizedThrowableProxy(cause);
        }

        @Override
        public IThrowableProxy[] getSuppressed() {
            IThrowableProxy[] suppressed = delegate.getSuppressed();
            if (suppressed == null || suppressed.length == 0) {
                return suppressed;
            }
            IThrowableProxy[] wrapped = new IThrowableProxy[suppressed.length];
            for (int i = 0; i < suppressed.length; i++) {
                wrapped[i] = suppressed[i] == null ? null : new SanitizedThrowableProxy(suppressed[i]);
            }
            return wrapped;
        }

        @Override
        public boolean isCyclic() {
            return delegate.isCyclic();
        }
    }
}