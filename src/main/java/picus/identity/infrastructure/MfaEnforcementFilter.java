package picus.identity.infrastructure;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import picus.identity.api.MfaLoginCompletion;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/** Ends required-MFA sessions immediately after an administrator resets the account's factor. */
class MfaEnforcementFilter extends OncePerRequestFilter {

    private final UserAccountRepository userAccounts;

    MfaEnforcementFilter(UserAccountRepository userAccounts) {
        this.userAccounts = userAccounts;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            chain.doFilter(request, response);
            return;
        }

        String path = PasswordChangeRequiredFilter.pathOf(request);
        if (authentication.getAuthorities().stream()
                .anyMatch(authority -> MfaAuthenticationFlow.MFA_PENDING_AUTHORITY.equals(authority.getAuthority()))) {
            if (!path.equals("/mfa") && !path.startsWith("/mfa/") && !path.equals("/logout")
                    && !"/privacy".equals(path) && !PasswordChangeRequiredFilter.isStaticAsset(path)) {
                response.sendRedirect(request.getContextPath() + "/mfa");
                return;
            }
            chain.doFilter(request, response);
            return;
        }
        if (!(authentication.getPrincipal() instanceof DatabaseUserPrincipal principal)) {
            chain.doFilter(request, response);
            return;
        }

        if (request.getSession(false) != null
                && Boolean.TRUE.equals(request.getSession(false).getAttribute(MfaLoginCompletion.RECOVERY_DISPLAY_REQUIRED))
                && !"/account/mfa/recovery".equals(path)
                && !"/logout".equals(path)
                && !PasswordChangeRequiredFilter.isStaticAsset(path)) {
            response.sendRedirect(request.getContextPath() + "/account/mfa/recovery");
            return;
        }

        UserAccount account = userAccounts.findByUsernameOrEmail(principal.getUsername()).orElse(null);
        boolean requiredButMissing = account != null && account.isMfaRequired() && !account.isMfaEnabled();
        if (account != null && (requiredButMissing || account.isMfaReactivationRequired())) {
            SecurityContextHolder.clearContext();
            if (request.getSession(false) != null) {
                request.getSession(false).invalidate();
            }
            response.sendRedirect(request.getContextPath() + "/login?mfaRequired");
            return;
        }
        chain.doFilter(request, response);
    }
}
