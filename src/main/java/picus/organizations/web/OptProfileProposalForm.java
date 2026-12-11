package picus.organizations.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dati inviati dall'OPT per proporre una modifica ai campi consentiti (US-34, Criterio 1).
 *
 * @param address nuovo indirizzo
 * @param contactPerson nuovo referente
 * @param contacts nuovi contatti (telefono, email o PEC)
 */
public record OptProfileProposalForm(
        @NotBlank(message = "Inserisci l'indirizzo") @Size(max = 255) String address,
        @NotBlank(message = "Inserisci il referente") @Size(max = 255) String contactPerson,
        @NotBlank(message = "Inserisci i contatti") @Size(max = 255) String contacts) {
}