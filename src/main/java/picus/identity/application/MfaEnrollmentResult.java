package picus.identity.application;

import java.util.List;

public record MfaEnrollmentResult(boolean enrolled, List<String> recoveryCodes) {
    public MfaEnrollmentResult {
        recoveryCodes = List.copyOf(recoveryCodes);
    }
}
