package picus.identity.application;

public record MfaSetupView(boolean enabled, boolean required, String secret, String qrImage) {
}
