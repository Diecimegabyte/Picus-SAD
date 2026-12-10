package picus.identity.infrastructure;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import picus.identity.domain.LoginAttempts;

/**
 * Ferma l'invio del modulo di accesso quando la coppia username e IP è bloccata (#157). Sta nella catena di Spring
 * Security prima del controllo della password: durante il blocco anche la password giusta non entra, altrimenti chi
 * prova le password a ripetizione si accorgerebbe di quella giusta.
 *
 * <p>Non è un {@code @Component}: lo aggiunge solo {@link SecurityConfiguration}, così Spring Boot non lo registra
 * una seconda volta come filtro di tutte le richieste.
 */
public class LoginAttemptsFilter extends OncePerRequestFilter {

    /** Parametro del modulo di accesso con username o email (default di Spring Security). */
    static final String IDENTIFIER_PARAMETER = "username";

    static final String BLOCKED_URL = "/login?blocked";

    private static final RequestMatcher LOGIN_SUBMISSION =
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/login");

    private final LoginAttempts loginAttempts;

    public LoginAttemptsFilter(LoginAttempts loginAttempts) {
        this.loginAttempts = Objects.requireNonNull(loginAttempts, "Tentativi di accesso obbligatori");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !LOGIN_SUBMISSION.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String identifier = request.getParameter(IDENTIFIER_PARAMETER);
        if (loginAttempts.blockedFor(identifier, request.getRemoteAddr()).isPresent()) {
            response.sendRedirect(request.getContextPath() + BLOCKED_URL);
            return;
        }
        chain.doFilter(request, response);
    }
}
