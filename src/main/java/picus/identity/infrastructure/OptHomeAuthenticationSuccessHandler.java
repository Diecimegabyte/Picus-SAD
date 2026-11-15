package picus.identity.infrastructure;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

/** In assenza di una destinazione salvata, l'OPT entra nell'area che evidenzia i nuovi esiti. */
class OptHomeAuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {
    @Override
    protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        boolean opt = authentication.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_OPERATORE_OPT"));
        return opt ? "/opt" : super.determineTargetUrl(request, response, authentication);
    }
}
