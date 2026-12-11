package picus.organizations.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dati dell'anagrafica di una OPT inviati dal form di modifica (US-01, criterio 1; US-34).
 */
public record OptForm(
        @NotNull(message = "Versione del modulo mancante: ricarica il modulo e riprova.") Long version,
        @NotBlank(message = "Inserisci la ragione sociale") @Size(max = 255) String name,
        @NotBlank(message = "Scegli il comune") @Size(max = 6) String municipalityCode,
        @NotBlank(message = "Inserisci l'indirizzo") @Size(max = 255) String address,
        @NotBlank(message = "Inserisci il codice fiscale") @Size(max = 255) String taxCode,
        @NotBlank(message = "Inserisci il referente") @Size(max = 255) String contactPerson,
        @Size(max = 255, message = "I contatti non possono superare 255 caratteri") String contacts,
        @Size(max = 100, message = "La tipologia non può superare 100 caratteri") String category) {

    /** Costruttore di compatibilità con contatti senza versione esplicita. */
    public OptForm(String name, String municipalityCode, String address, String taxCode,
                   String contactPerson, String contacts, String category) {
        this(null, name, municipalityCode, address, taxCode, contactPerson, contacts, category);
    }

    /** Costruttore di compatibilità per i chiamanti precedenti a US-34. */
    public OptForm(String name, String municipalityCode, String address, String taxCode,
                   String contactPerson, String category) {
        this(null, name, municipalityCode, address, taxCode, contactPerson, null, category);
    }

    /** Tipologie proposte nel form; resta possibile scriverne un'altra. */
    public static final java.util.List<String> SUGGESTED_CATEGORIES =
            java.util.List.of("Parrocchia", "Comune", "Protezione Civile", "Altro");
}