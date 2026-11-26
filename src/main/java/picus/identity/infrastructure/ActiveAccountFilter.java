package picus.identity.infrastructure;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/**
 * Chiude le sessioni degli account revocati (US-01, criterio 4): alla prima richiesta dopo la revoca
 * la sessione viene invalidata e l'utente torna alla pagina di login.
 */
class ActiveAccountFilter extends OncePerRequestFilter {

    private final UserAccountRepository userAccounts;

    ActiveAccountFilter(UserAccountRepository userAccounts) {
        this.userAccounts = userAccounts;
    }

    /** Le risorse statiche non servono un account attivo: niente query per ognuna. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return PasswordChangeRequiredFilter.isStaticAsset(PasswordChangeRequiredFilter.pathOf(request));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws ServletException, IOException {

        Authentication authentication =
            SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            chain.doFilter(request, response);
            return;
        }

        if (!(authentication.getPrincipal()
                instanceof DatabaseUserPrincipal principal)) {
            chain.doFilter(request, response);
            return;
        }

        boolean active = userAccounts
            .findByUsernameOrEmail(principal.getUsername())
            .map(UserAccount::isActive)
            .orElse(false);

        if (!active) {
            SecurityContextHolder.clearContext();

            HttpSession session = request.getSession(false);

            if (session != null) {
                session.invalidate();
            }

            response.sendRedirect(
                request.getContextPath() + "/login?revoked"
            );
            return;
        }

        chain.doFilter(request, response);
    }
}