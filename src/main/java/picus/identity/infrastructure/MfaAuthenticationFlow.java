package picus.identity.infrastructure;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;
import picus.identity.api.MfaLoginCompletion;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/** Keeps password-only authentication out of the application until the MFA challenge is complete. */
@Component
public class MfaAuthenticationFlow implements AuthenticationSuccessHandler, MfaLoginCompletion {

    static final String MFA_PENDING_AUTHORITY = "MFA_PENDING";

    private final UserAccountRepository userAccounts;
    private final UserDetailsService userDetailsService;
    private final SecurityContextRepository contextRepository;
    private final SessionAuthenticationStrategy completionSessionStrategy;
    private final RoleHomeAuthenticationSuccessHandler roleHomeHandler = new RoleHomeAuthenticationSuccessHandler();

    public MfaAuthenticationFlow(
            UserAccountRepository userAccounts,
            UserDetailsService userDetailsService,
            SecurityContextRepository contextRepository,
            SessionAuthenticationStrategy completionSessionStrategy) {
        this.userAccounts = userAccounts;
        this.userDetailsService = userDetailsService;
        this.contextRepository = contextRepository;
        this.completionSessionStrategy = completionSessionStrategy;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {
        UserAccount account = userAccounts.findByUsernameOrEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Account autenticato non trovato."));
        if (!account.isMfaRequired() && !account.isMfaEnabled() && !account.isMfaReactivationRequired()) {
            contextRepository.saveContext(SecurityContextHolder.getContext(), request, response);
            roleHomeHandler.onAuthenticationSuccess(request, response, authentication);
            return;
        }
        var session = request.getSession(true);
        session.removeAttribute(REACTIVATION_AUTHORIZED);
        session.removeAttribute(RECOVERY_DISPLAY_REQUIRED);
        session.removeAttribute(RECOVERY_CODES);
        session.setAttribute(PENDING_USERNAME, account.getUsername());
        SecurityContext limitedContext = SecurityContextHolder.createEmptyContext();
        limitedContext.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                account.getUsername(), null, java.util.List.of(new SimpleGrantedAuthority(MFA_PENDING_AUTHORITY))));
        SecurityContextHolder.setContext(limitedContext);
        contextRepository.saveContext(limitedContext, request, response);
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
        completionSessionStrategy.onAuthentication(authentication, request, response);
        if (request.getSession(false) != null) {
            request.getSession(false).removeAttribute(PENDING_USERNAME);
            request.getSession(false).removeAttribute(PENDING_SETUP_SECRET);
            request.getSession(false).removeAttribute(REACTIVATION_AUTHORIZED);
            if (showRecoveryCodes) {
                request.getSession(false).setAttribute(RECOVERY_DISPLAY_REQUIRED, true);
            }
        }
        SecurityContext completedContext = SecurityContextHolder.createEmptyContext();
        completedContext.setAuthentication(authentication);
        SecurityContextHolder.setContext(completedContext);
        contextRepository.saveContext(completedContext, request, response);
        if (showRecoveryCodes) {
            response.sendRedirect(request.getContextPath() + "/account/mfa/recovery");
        } else {
            roleHomeHandler.onAuthenticationSuccess(request, response, authentication);
        }
    }
}
