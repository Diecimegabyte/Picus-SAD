package picus.identity.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import picus.identity.domain.OperatorType;

/**
 * Dati del form di modifica di un account (US-01). Tipologia, nome e telefono valgono solo per gli
 * Operatori pagati dal Banco e sono controllati nel livello application.
 *
 * @param email email di accesso
 * @param type tipologia dell'operatore
 * @param fullName nome dell'operatore
 * @param phone telefono dell'operatore
 */
public record EditAccountForm(
        @NotBlank(message = "Inserisci l'email") @Size(max = 255) String email,
        OperatorType type,
        @Size(max = 255) String fullName,
        @Size(max = 40) String phone) {
}
