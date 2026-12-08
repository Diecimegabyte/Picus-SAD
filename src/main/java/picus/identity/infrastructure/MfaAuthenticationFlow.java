package picus.identity.infrastructure;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;
import picus.identity.api.MfaLoginCompletion;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/** Keeps password-only authentication out of the application until the MFA challenge is complete. */
@Component
public class MfaAuthenticationFlow implements AuthenticationSuccessHandler, MfaLoginCompletion {

    private final UserAccountRepository userAccounts;
    private final UserDetailsService userDetailsService;
    private final SecurityContextRepository contextRepository;
    private final RoleHomeAuthenticationSuccessHandler roleHomeHandler = new RoleHomeAuthenticationSuccessHandler();

    public MfaAuthenticationFlow(
            UserAccountRepository userAccounts,
            UserDetailsService userDetailsService,
            SecurityContextRepository contextRepository) {
        this.userAccounts = userAccounts;
        this.userDetailsService = userDetailsService;
        this.contextRepository = contextRepository;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {
        UserAccount account = userAccounts.findByUsernameOrEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Account autenticato non trovato."));
        if (!account.isMfaRequired() && !account.isMfaEnabled()) {
            roleHomeHandler.onAuthenticationSuccess(request, response, authentication);
            return;
        }
        request.getSession(true).setAttribute(PENDING_USERNAME, account.getUsername());
        SecurityContextHolder.clearContext();
        contextRepository.saveContext(SecurityContextHolder.createEmptyContext(), request, response);
        response.sendRedirect(request.getContextPath() + (account.isMfaEnabled() ? "/mfa/verify" : "/mfa"));
    }

    @Override
    public void complete(
            String username, HttpServletRequest request, HttpServletResponse response, boolean showRecoveryCodes)
            throws IOException, ServletException {
        UserDetails user = userDetailsService.loadUserByUsername(username);
        if (!user.isEnabled()) {
            throw new DisabledException("Account disattivato");
        }
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                user, null, user.getAuthorities());
        if (request.getSession(false) != null) {
            request.getSession(false).removeAttribute(PENDING_USERNAME);
            request.getSession(false).removeAttribute(PENDING_SETUP_SECRET);
            if (showRecoveryCodes) {
                request.getSession(false).setAttribute(RECOVERY_DISPLAY_REQUIRED, true);
            }
        }
        SecurityContextHolder.getContext().setAuthentication(authentication);
        contextRepository.saveContext(SecurityContextHolder.getContext(), request, response);
        if (showRecoveryCodes) {
            response.sendRedirect(request.getContextPath() + "/account/mfa/recovery");
        } else {
            roleHomeHandler.onAuthenticationSuccess(request, response, authentication);
        }
    }
}
