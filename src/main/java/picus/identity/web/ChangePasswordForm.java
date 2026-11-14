package picus.identity.web;

import jakarta.validation.constraints.NotBlank;

/**
 * Dati inviati dalla pagina di cambio password (US-02, Fase B).
 *
 * <p>Le regole sulla nuova password (lunghezza, diversità) sono nel livello application, non qui.
 *
 * @param currentPassword password attuale
 * @param newPassword nuova password
 * @param confirmPassword ripetizione della nuova password
 */
public record ChangePasswordForm(
        @NotBlank(message = "Inserisci la password attuale") String currentPassword,
        @NotBlank(message = "Inserisci la nuova password") String newPassword,
        @NotBlank(message = "Ripeti la nuova password") String confirmPassword) {
}
