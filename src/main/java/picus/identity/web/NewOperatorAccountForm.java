package picus.identity.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import picus.identity.domain.OperatorType;

/**
 * Dati del form di creazione di un account di Operatore pagato dal Banco (US-01, criterio 1). Le
 * regole su username, email e password sono nel livello application.
 *
 * @param username username di accesso
 * @param email email di accesso, usata anche come contatto
 * @param initialPassword password iniziale, da comunicare fuori dall'app
 * @param confirmPassword ripetizione della password iniziale
 * @param type tipologia
 * @param fullName nome e cognome
 * @param phone telefono
 */
public record NewOperatorAccountForm(
        @NotBlank(message = "Inserisci lo username") @Size(max = 100) String username,
        @NotBlank(message = "Inserisci l'email") @Size(max = 255) String email,
        @NotBlank(message = "Inserisci la password iniziale") String initialPassword,
        @NotBlank(message = "Ripeti la password iniziale") String confirmPassword,
        @NotNull(message = "Scegli la tipologia") OperatorType type,
        @NotBlank(message = "Inserisci il nome") @Size(max = 255) String fullName,
        @NotBlank(message = "Inserisci il telefono") @Size(max = 40) String phone) {

    static NewOperatorAccountForm empty() {
        return new NewOperatorAccountForm("", "", "", "", null, "", "");
    }
}
