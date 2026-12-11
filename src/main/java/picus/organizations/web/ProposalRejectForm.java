package picus.organizations.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Motivazione obbligatoria inserita dal Banco o dall'Amministratore per respingere
 * una proposta di modifica anagrafica (US-34, Criterio 3).
 *
 * @param reason motivo del rifiuto
 */
public record ProposalRejectForm(
        @NotBlank(message = "Inserisci il motivo del rifiuto")
        @Size(max = 500, message = "Il motivo non può superare 500 caratteri") String reason) {
}