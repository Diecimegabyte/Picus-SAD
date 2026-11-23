package picus.communications.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.RecipientGroupType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
public class CreateCommunicationForm {

    @NotBlank(message = "Il titolo è obbligatorio")
    @Size(max = 200, message = "Il titolo non può superare 200 caratteri")
    private String title;

    @NotBlank(message = "Il contenuto è obbligatorio")
    private String content;

    @NotNull(message = "Seleziona una categoria di destinatari")
    private RecipientGroupType recipientGroup;

    private Set<UUID> targetOrganizationIds = new HashSet<>();

    @NotNull(message = "Seleziona la tipologia di comunicazione")
    private CommunicationCategory category = CommunicationCategory.INSTITUTIONAL;
}