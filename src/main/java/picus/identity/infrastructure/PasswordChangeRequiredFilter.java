package picus.identity.infrastructure;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Porta al cambio password chi deve ancora cambiare la password al primo accesso (US-02, Fase B).
 *
 * <p>Il filtro non è un bean: viene aggiunto solo alla catena di sicurezza in
 * {@link SecurityConfiguration}, così Spring Boot non lo registra due volte.
 */
class PasswordChangeRequiredFilter extends OncePerRequestFilter {

    static final String AUTHORITY = "PASSWORD_CHANGE_REQUIRED";
    static final String CHANGE_PASSWORD_PATH = "/account/password";
    private static final String MFA_RECOVERY_PATH = "/account/mfa/recovery";

    /**
     * Reindirizza alla pagina di cambio password, salvo che la richiesta riguardi già quella pagina, il logout,
     * l'informativa privacy (#172) o lo stile e i font che la pagina usa.
     *
     * @param request richiesta corrente
     * @param response risposta corrente
     * @param chain catena dei filtri
     * @throws ServletException in caso di errore del filtro successivo
     * @throws IOException in caso di errore di I/O
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean changeRequired = hasPasswordChangeRequired(SecurityContextHolder.getContext().getAuthentication());
        // Con MockMvc getServletPath() è vuoto: il percorso si ricava dall'URI, senza il context path.
        String path = pathOf(request);
        // L'informativa resta leggibile anche al primo accesso, prima del cambio password (#172).
        if (changeRequired && !CHANGE_PASSWORD_PATH.equals(path) && !MFA_RECOVERY_PATH.equals(path)
                && !"/logout".equals(path) && !"/privacy".equals(path) && !isStaticAsset(path)) {
            response.sendRedirect(request.getContextPath() + CHANGE_PASSWORD_PATH);
            return;
        }
        chain.doFilter(request, response);
    }

    /** Percorso della richiesta senza context path. */
    static String pathOf(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    /** Risorse statiche, le stesse aperte a tutti in {@link SecurityConfiguration}: non vanno reindirizzate. */
    static boolean isStaticAsset(String path) {
        return path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/fonts/")
            || path.startsWith("/img/");
    }

    private static boolean hasPasswordChangeRequired(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                    .anyMatch(authority -> AUTHORITY.equals(authority.getAuthority()));
    }
}
