package picus.identity.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import picus.identity.application.MfaEnrollmentResult;
import picus.identity.application.MfaService;
import picus.identity.application.MfaSetupView;
import picus.identity.application.MfaVerificationResult;
import picus.identity.api.MfaLoginCompletion;

@Controller
@RequiredArgsConstructor
class MfaController {

    private static final String SETUP_VIEW = "identity/mfa-setup";
    private static final String REACTIVATE_VIEW = "identity/mfa-reactivate";
    private static final String VERIFY_VIEW = "identity/mfa-verify";
    private static final String SETUP_SECRET = MfaLoginCompletion.PENDING_SETUP_SECRET;
    private static final String PENDING_USERNAME = MfaLoginCompletion.PENDING_USERNAME;
    private static final String RECOVERY_CODES = MfaLoginCompletion.RECOVERY_CODES;
    private static final String RECOVERY_DISPLAY_REQUIRED = MfaLoginCompletion.RECOVERY_DISPLAY_REQUIRED;
    private static final String REACTIVATION_AUTHORIZED = MfaLoginCompletion.REACTIVATION_AUTHORIZED;

    private final MfaService mfa;
    private final MfaLoginCompletion authenticationFlow;

    @ModelAttribute
    void preventCaching(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
    }

    @GetMapping("/mfa")
    String challengeOrSetup(HttpServletRequest request, Authentication authentication, Model model) {
        String pendingUsername = pendingUsername(request);
        if (pendingUsername == null) {
            return authentication != null && authentication.isAuthenticated()
                    && !(authentication instanceof AnonymousAuthenticationToken)
                    ? "redirect:/account/mfa" : "redirect:/login";
        }
        var status = mfa.status(pendingUsername);
        if (status.enabled()) {
            return "redirect:/mfa/verify";
        }
        var session = request.getSession(false);
        if (status.reactivationRequired()
                && (session == null || !Boolean.TRUE.equals(session.getAttribute(REACTIVATION_AUTHORIZED)))) {
            if (request.getParameter("reactivationError") != null) {
                model.addAttribute("reactivationError", true);
            }
            return REACTIVATE_VIEW;
        }
        return showSetup(pendingUsername, request, model, false);
    }

    @GetMapping("/mfa/verify")
    String verifyForm(HttpServletRequest request, Model model) {
        String username = pendingUsername(request);
        if (username == null) {
            return "redirect:/login";
        }
        if (!mfa.status(username).enabled()) {
            return "redirect:/mfa";
        }
        if (request.getParameter("error") != null) {
            model.addAttribute("error", "Codice non valido o accesso temporaneamente bloccato. Riprova più tardi.");
        }
        return VERIFY_VIEW;
    }

    @PostMapping("/mfa/reactivate")
    void authorizeReactivation(
            @RequestParam String authorizationCode,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        String username = pendingUsername(request);
        if (username == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (!mfa.authorizeReactivation(username, authorizationCode)) {
            response.sendRedirect(request.getContextPath() + "/mfa?reactivationError");
            return;
        }
        request.getSession(true).setAttribute(REACTIVATION_AUTHORIZED, true);
        response.sendRedirect(request.getContextPath() + "/mfa");
    }

    @PostMapping("/mfa/verify")
    void verifyCode(
            @RequestParam String code,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException, ServletException {
        String username = pendingUsername(request);
        if (username == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        MfaVerificationResult result = mfa.verify(username, code);
        if (result != MfaVerificationResult.SUCCESS) {
            response.sendRedirect(request.getContextPath() + "/mfa/verify?error");
            return;
        }
        authenticationFlow.complete(username, request, response, false);
    }

    @GetMapping("/account/mfa")
    String profile(Principal principal, HttpServletRequest request, Model model) {
        var status = mfa.status(principal.getName());
        model.addAttribute("enabled", status.enabled());
        model.addAttribute("required", status.required());
        if (!status.enabled()) {
            return showSetup(status.username(), request, model, true);
        }
        return "identity/mfa-profile";
    }

    @GetMapping("/account/mfa/recovery")
    String recoveryCodes(HttpServletRequest request, Model model) {
        var session = request.getSession(false);
        Object savedCodes = session == null ? null : session.getAttribute(RECOVERY_CODES);
        if (!(savedCodes instanceof List<?>)) {
            return "redirect:/account/mfa";
        }
        model.addAttribute("recoveryCodes", savedCodes);
        model.addAttribute("enabled", true);
        if (session != null) {
            session.removeAttribute(RECOVERY_CODES);
            session.removeAttribute(RECOVERY_DISPLAY_REQUIRED);
        }
        return "identity/mfa-profile";
    }

    @PostMapping("/account/mfa/recovery/continue")
    void continueAfterRecoveryCodes(
            Principal principal, HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        authenticationFlow.complete(principal.getName(), request, response, false);
    }

    @PostMapping("/mfa/enroll")
    void enroll(
            @RequestParam String code,
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException, ServletException {
        String pending = pendingUsername(request);
        String username = pending != null ? pending
                : authentication == null || authentication instanceof AnonymousAuthenticationToken
                        ? null : authentication.getName();
        var session = request.getSession(false);
        String secret = session == null ? null : (String) session.getAttribute(SETUP_SECRET);
        if (username == null || secret == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        boolean reactivationAuthorized = session != null
                && Boolean.TRUE.equals(session.getAttribute(REACTIVATION_AUTHORIZED));
        MfaEnrollmentResult result = mfa.confirmEnrollment(username, secret, code, reactivationAuthorized);
        if (!result.enrolled()) {
            response.sendRedirect(request.getContextPath() + (pending != null ? "/mfa?error" : "/account/mfa?error"));
            return;
        }
        session.setAttribute(RECOVERY_CODES, result.recoveryCodes());
        if (pending != null) {
            authenticationFlow.complete(username, request, response, true);
            return;
        }
        session.setAttribute(RECOVERY_DISPLAY_REQUIRED, true);
        session.removeAttribute(SETUP_SECRET);
        response.sendRedirect(request.getContextPath() + "/account/mfa/recovery");
    }

    private String showSetup(String username, HttpServletRequest request, Model model, boolean profile) {
        var session = request.getSession(true);
        String secret = (String) session.getAttribute(SETUP_SECRET);
        if (secret == null) {
            secret = mfa.newSetupSecret();
            session.setAttribute(SETUP_SECRET, secret);
        }
        MfaSetupView setup = mfa.setupView(username, secret);
        model.addAttribute("qrImage", setup.qrImage());
        model.addAttribute("secret", setup.secret());
        model.addAttribute("profile", profile);
        if (request.getParameter("error") != null) {
            model.addAttribute("setupError", "Codice non valido o accesso temporaneamente bloccato. Riprova tra poco.");
        }
        return SETUP_VIEW;
    }

    private static String pendingUsername(HttpServletRequest request) {
        Object value = request.getSession(false) == null
                ? null : request.getSession(false).getAttribute(PENDING_USERNAME);
        return value instanceof String username ? username : null;
    }
}
