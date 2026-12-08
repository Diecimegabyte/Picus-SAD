package picus.identity.api;

/** Boundary for rendering a TOTP provisioning URI as a QR image. */
public interface MfaQrCodeGenerator {

    String generatePngBase64(String provisioningUri);
}
