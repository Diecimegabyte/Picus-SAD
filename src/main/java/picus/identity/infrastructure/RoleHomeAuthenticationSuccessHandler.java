package picus.identity.infrastructure;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import picus.identity.domain.Role;

/** In assenza di una destinazione salvata, smista ogni ruolo nella propria area operativa. */
class RoleHomeAuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private static final Map<String, String> ROLE_HOME_PATHS = Map.of(
            "ROLE_" + Role.OPERATORE_OPT.name(), "/opt",
            "ROLE_" + Role.OPERATORE_BANCO.name(), "/banco",
            "ROLE_" + Role.OPERATORE_PAGATO_DAL_BANCO.name(), "/operatore",
            "ROLE_" + Role.AMMINISTRATORE_ACCOUNT.name(), "/admin"
    );

    @Override
    protected String determineTargetUrl(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(ROLE_HOME_PATHS::containsKey)
                .findFirst()
                .map(ROLE_HOME_PATHS::get)
                .orElseGet(() -> super.determineTargetUrl(request, response, authentication));
    }
}