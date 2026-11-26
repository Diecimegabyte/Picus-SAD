package picus.communications.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.validation.BindingResult;
import picus.communications.domain.AudienceType;
import picus.communications.domain.CommunicationCategory;

import java.util.Set;
import java.util.UUID;

/**
 * Dati del form di invio di una comunicazione (US-12a, US-24 AC 3).
 *
 * @param title oggetto
 * @param content testo
 * @param category tipologia della comunicazione
 * @param audience a chi mandarla
 * @param groupId gruppo scelto, solo per {@link AudienceType#GRUPPO}
 * @param excludedIds destinatari spuntati da escludere; mai {@code null}
 * @param communicationId identificativo dell'invio, generato all'apertura del form: due POST uguali creano una sola comunicazione
 */
public record CreateCommunicationForm(
        @NotBlank(message = "Scrivi l'oggetto")
        @Size(max = 200, message = "L'oggetto non può superare 200 caratteri") String title,
        @NotBlank(message = "Scrivi il testo della comunicazione") String content,
        @NotNull(message = "Scegli la tipologia") CommunicationCategory category,
        @NotNull(message = "Scegli a chi mandarla") AudienceType audience,
        UUID groupId,
        Set<UUID> excludedIds,
        UUID communicationId) {

    /** Nessuna casella spuntata arriva come {@code null}: diventa un insieme vuoto. */
    public CreateCommunicationForm {
        excludedIds = excludedIds == null ? Set.of() : Set.copyOf(excludedIds);
    }

    /**
     * Form vuoto: comunicazione istituzionale a tutte le OPT.
     *
     * @return form da mostrare
     */
    static CreateCommunicationForm empty() {
        return new CreateCommunicationForm(null, null, CommunicationCategory.INSTITUTIONAL, AudienceType.TUTTE_LE_OPT, null, Set.of(), UUID.randomUUID());
    }

    /**
     * Stessi dati con un nuovo identificativo, per inviare come nuova comunicazione ciò che il Banco ha riscritto.
     *
     * @return copia del form con un id appena generato
     */
    CreateCommunicationForm withNewCommunicationId() {
        return new CreateCommunicationForm(title, content, category, audience, groupId, excludedIds, UUID.randomUUID());
    }

    /**
     * Con la scelta «un gruppo» il gruppo è obbligatorio.
     *
     * @param result esito della validazione a cui aggiungere l'errore
     */
    void validate(BindingResult result) {
        if (audience == AudienceType.GRUPPO && groupId == null) {
            result.rejectValue("groupId", "NotNull", "Scegli il gruppo");
        }
    }
}
