package picus.identity.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dati del form di creazione di un account OPT (US-01, criterio 1). Le regole su username, email e
 * password sono nel livello application.
 *
 * @param username username di accesso
 * @param email email di accesso
 * @param initialPassword password iniziale, da comunicare fuori dall'app
 * @param confirmPassword ripetizione della password iniziale
 * @param name ragione sociale
 * @param municipalityCode codice ISTAT del comune, scelto dall'elenco
 * @param address indirizzo
 * @param taxCode codice fiscale
 * @param contactPerson referente
 */
public record NewOptAccountForm(
        @NotBlank(message = "Inserisci lo username") @Size(max = 100) String username,
        @NotBlank(message = "Inserisci l'email") @Size(max = 255) String email,
        @NotBlank(message = "Inserisci la password iniziale") String initialPassword,
        @NotBlank(message = "Ripeti la password iniziale") String confirmPassword,
        @NotBlank(message = "Inserisci la ragione sociale") @Size(max = 255) String name,
        @NotBlank(message = "Scegli il comune") @Size(max = 6) String municipalityCode,
        @NotBlank(message = "Inserisci l'indirizzo") @Size(max = 255) String address,
        @NotBlank(message = "Inserisci il codice fiscale") @Size(max = 255) String taxCode,
        @NotBlank(message = "Inserisci il referente") @Size(max = 255) String contactPerson) {

    static NewOptAccountForm empty() {
        return new NewOptAccountForm("", "", "", "", "", "", "", "", "");
    }
}
