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
 * @param category tipologia facoltativa dell'OPT, usata dai gruppi di destinatari del Banco (US-24)
 */
public record OptForm(
        @NotBlank(message = "Inserisci la ragione sociale") @Size(max = 255) String name,
        @NotBlank(message = "Inserisci il comune") @Size(max = 255) String municipality,
        @NotBlank(message = "Inserisci l'indirizzo") @Size(max = 255) String address,
        @NotBlank(message = "Inserisci il codice fiscale") @Size(max = 255) String taxCode,
        @NotBlank(message = "Inserisci il referente") @Size(max = 255) String contactPerson,
        @Size(max = 100, message = "La tipologia non può superare 100 caratteri") String category) {

    /** Tipologie proposte nel form; resta possibile scriverne un'altra. */
    public static final java.util.List<String> SUGGESTED_CATEGORIES =
        java.util.List.of("Parrocchia", "Comune", "Protezione Civile", "Altro");
}
