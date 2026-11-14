package picus.identity.web;

import jakarta.validation.constraints.NotBlank;

/**
 * Dati inviati dalla pagina di nuova password dal link di reset (US-02, Fase C).
 *
 * <p>Le regole sulla nuova password sono nel livello application, non qui.
 *
 * @param token token ricevuto nel link
 * @param newPassword nuova password
 * @param confirmPassword ripetizione della nuova password
 */
public record PasswordResetForm(
        @NotBlank String token,
        @NotBlank(message = "Inserisci la nuova password") String newPassword,
        @NotBlank(message = "Ripeti la nuova password") String confirmPassword) {
}
