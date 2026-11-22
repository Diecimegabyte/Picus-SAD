package picus.communications.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.springframework.validation.BindingResult;
import picus.communications.api.GroupCompositionType;
import picus.communications.api.RecipientGroupType;

/**
 * Form di inserimento e modifica di un gruppo di destinatari (US-24).
 */
@Getter
@Setter
public class RecipientGroupForm {

    @NotBlank(message = "Il nome del gruppo è obbligatorio")
    @Size(max = 150, message = "Il nome non può superare 150 caratteri")
    private String name;

    @Size(max = 1000, message = "La descrizione non può superare 1000 caratteri")
    private String description;

    @NotNull(message = "Seleziona la tipologia di destinatari")
    private RecipientGroupType targetType = RecipientGroupType.OPT;

    @NotNull(message = "Seleziona la modalità di composizione")
    private GroupCompositionType compositionType = GroupCompositionType.TIPOLOGIA;

    private String filterTypology;

    private Set<UUID> memberIds = new HashSet<>();

    public RecipientGroupForm() {
    }

    public RecipientGroupForm(
            String name,
            String description,
            RecipientGroupType targetType,
            GroupCompositionType compositionType,
            String filterTypology,
            Set<UUID> memberIds) {
        this.name = name;
        this.description = description;
        this.targetType = targetType;
        this.compositionType = compositionType;
        this.filterTypology = filterTypology;
        if (memberIds != null) {
            this.memberIds.addAll(memberIds);
        }
    }

    /**
     * Valida la consistenza tra la modalità di composizione e i campi condizionali.
     */
    public void validate(BindingResult result) {
        if (compositionType == GroupCompositionType.TIPOLOGIA) {
            if (filterTypology == null || filterTypology.trim().isBlank()) {
                result.rejectValue("filterTypology", "NotBlank", "Seleziona una tipologia per il filtro");
            }
        } else if (compositionType == GroupCompositionType.MANUALE) {
            if (memberIds == null || memberIds.isEmpty()) {
                result.rejectValue("memberIds", "NotEmpty", "Seleziona almeno un destinatario per la composizione a mano");
            }
        }
    }
}
