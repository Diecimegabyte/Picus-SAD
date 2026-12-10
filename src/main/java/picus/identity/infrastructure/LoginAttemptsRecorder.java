package picus.identity.infrastructure;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import picus.identity.domain.LoginAttempts;

/**
 * Registra l'esito di ogni invio del modulo di accesso (#157). Usa lo username o l'email scritti nel modulo, non lo
 * username dell'account: così errori e successo si contano sulla stessa coppia anche quando si entra con l'email, e
 * gli errori su identificativi inesistenti si contano come gli altri, senza rivelare quali account esistono.
 */
final class LoginAttemptsRecorder {

    private LoginAttemptsRecorder() {
    }

    /** Conta l'errore e poi torna alla pagina di accesso con il messaggio di credenziali non corrette. */
    static AuthenticationFailureHandler recordingFailures(LoginAttempts loginAttempts) {
        Objects.requireNonNull(loginAttempts, "Tentativi di accesso obbligatori");
        SimpleUrlAuthenticationFailureHandler delegate = new SimpleUrlAuthenticationFailureHandler("/login?error");
        return (HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) -> {
            loginAttempts.recordFailure(identifier(request), request.getRemoteAddr());
            delegate.onAuthenticationFailure(request, response, exception);
        };
    }

    /** Azzera gli errori della coppia e poi porta l'utente alla pagina del suo ruolo. */
    static AuthenticationSuccessHandler recordingSuccess(
            LoginAttempts loginAttempts, AuthenticationSuccessHandler delegate) {
        Objects.requireNonNull(loginAttempts, "Tentativi di accesso obbligatori");
        Objects.requireNonNull(delegate, "Destinazione dopo l'accesso obbligatoria");
        return (HttpServletRequest request, HttpServletResponse response, Authentication authentication)
                -> onSuccess(loginAttempts, delegate, request, response, authentication);
    }

    private static void onSuccess(LoginAttempts loginAttempts, AuthenticationSuccessHandler delegate,
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {
        loginAttempts.recordSuccess(identifier(request), request.getRemoteAddr());
        delegate.onAuthenticationSuccess(request, response, authentication);
    }

    private static String identifier(HttpServletRequest request) {
        return request.getParameter(LoginAttemptsFilter.IDENTIFIER_PARAMETER);
    }
}
