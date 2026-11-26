package picus.providers.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import picus.providers.domain.OperatorSheet;

/**
 * Form della scheda operatore (US-06). Il campo {@code tipo} è {@code BANCO} o {@code OPT}; in modifica segue la
 * categoria della scheda. I campi obbligatori dipendono dal tipo e si controllano nel controller.
 */
@Getter
@Setter
public class OperatorSheetForm {

    /** {@code BANCO} per l'Operatore pagato dal Banco, {@code OPT} per l'operatore messo a disposizione da un'OPT. */
    private String tipo = "BANCO";

    private UUID accountUserId;

    private UUID organizationId;

    @Size(max = OperatorSheet.MAX_NAME, message = "Nome e cognome non possono superare 150 caratteri")
    private String fullName;

    @Size(max = OperatorSheet.MAX_PHONE, message = "Il telefono non può superare 40 caratteri")
    private String phone;

    @Size(max = OperatorSheet.MAX_EMAIL, message = "L’email non può superare 150 caratteri")
    private String email;

    @NotBlank(message = "La qualifica è obbligatoria")
    @Size(max = 120, message = "La qualifica non può superare 120 caratteri")
    private String qualification;

    private boolean inPerson;

    private boolean remote;

    private String municipalityCode;

    private Set<String> coveredMunicipalityCodes = new HashSet<>();

    private Set<UUID> measureIds = new HashSet<>();

    /**
     * Dice se la scheda è di un operatore messo a disposizione da un'OPT.
     *
     * @return {@code true} per il tipo OPT
     */
    public boolean isOpt() {
        return "OPT".equals(tipo);
    }
}
