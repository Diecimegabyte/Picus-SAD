package picus.organizations.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dati dell'anagrafica di una OPT inviati dal form di modifica (US-01, criterio 1).
 *
 * @param name ragione sociale
 * @param municipality comune
 * @param address indirizzo
 * @param taxCode codice fiscale
 * @param contactPerson referente
 */
public record OptForm(
        @NotBlank(message = "Inserisci la ragione sociale") @Size(max = 255) String name,
        @NotBlank(message = "Inserisci il comune") @Size(max = 255) String municipality,
        @NotBlank(message = "Inserisci l'indirizzo") @Size(max = 255) String address,
        @NotBlank(message = "Inserisci il codice fiscale") @Size(max = 255) String taxCode,
        @NotBlank(message = "Inserisci il referente") @Size(max = 255) String contactPerson) {
}
