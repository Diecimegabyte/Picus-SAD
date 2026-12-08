package picus.identity.api;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Boundary for completing the Spring Security phase after an MFA challenge. */
public interface MfaLoginCompletion {

    String PENDING_USERNAME = "picus.mfa.pending-username";
    String PENDING_SETUP_SECRET = "picus.mfa.setup-secret";
    String REACTIVATION_AUTHORIZED = "picus.mfa.reactivation-authorized";
    String RECOVERY_DISPLAY_REQUIRED = "picus.mfa.recovery-display-required";
    String RECOVERY_CODES = "picus.mfa.recovery-codes";

    void complete(String username, HttpServletRequest request, HttpServletResponse response, boolean showRecoveryCodes)
            throws IOException, ServletException;
}
