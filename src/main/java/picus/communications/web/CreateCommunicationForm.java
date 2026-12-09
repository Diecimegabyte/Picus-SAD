package picus.communications.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.validation.BindingResult;
import picus.communications.domain.AudienceType;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.ContentFormat;

import java.util.Set;
import java.util.UUID;

/**
 * Dati del form di invio di una comunicazione (US-12a, US-24 AC 3, US-18 AC 2).
 *
 * @param title oggetto
 * @param content testo
 * @param category tipologia della comunicazione
 * @param audience a chi mandarla
 * @param groupId gruppo scelto, solo per {@link AudienceType#GRUPPO}
 * @param excludedIds destinatari spuntati da escludere; mai {@code null}
 * @param communicationId identificativo dell'invio, generato all'apertura del form: due POST uguali creano una sola comunicazione
 * @param selectedIds destinatari spuntati, solo per {@link AudienceType#OPERATORI_SCELTI} e {@link AudienceType#OPT_SCELTE};
 *                    mai {@code null}
 * @param contentFormat formato del testo: HTML quando lo scrive l'editor (ADR-012), testo semplice senza JavaScript
 */
public record CreateCommunicationForm(
        @NotBlank(message = "Scrivi l'oggetto")
        @Size(max = 200, message = "L'oggetto non può superare 200 caratteri") String title,
        @NotBlank(message = "Scrivi il testo della comunicazione") String content,
        @NotNull(message = "Scegli la tipologia") CommunicationCategory category,
        @NotNull(message = "Scegli a chi mandarla") AudienceType audience,
        UUID groupId,
        Set<UUID> excludedIds,
        UUID communicationId,
        Set<UUID> selectedIds,
        ContentFormat contentFormat) {

    /** Nessuna casella spuntata arriva come {@code null}: diventa un insieme vuoto. */
    public CreateCommunicationForm {
        excludedIds = excludedIds == null ? Set.of() : Set.copyOf(excludedIds);
        selectedIds = selectedIds == null ? Set.of() : Set.copyOf(selectedIds);
        contentFormat = contentFormat == null ? ContentFormat.PLAIN : contentFormat;
    }

    /**
     * Form vuoto: comunicazione istituzionale a tutte le OPT.
     *
     * @return form da mostrare
     */
    static CreateCommunicationForm empty() {
        return new CreateCommunicationForm(null, null, CommunicationCategory.INSTITUTIONAL, AudienceType.TUTTE_LE_OPT,
                null, Set.of(), UUID.randomUUID(), Set.of(), ContentFormat.PLAIN);
    }

    /**
     * Form già compilato da un'altra pagina, per esempio il sollecito della dashboard delle schede (US-18 AC 2).
     * Il Banco lo rilegge e lo invia: nulla parte senza la sua conferma. I valori mancanti restano quelli del form vuoto.
     *
     * @param title oggetto proposto, anche {@code null}
     * @param content testo proposto, anche {@code null}
     * @param category tipologia proposta, anche {@code null}
     * @param audience scelta dei destinatari proposta, anche {@code null}
     * @param selectedIds operatori o OPT da spuntare, anche {@code null}
     * @return form da mostrare, con un nuovo identificativo di invio
     */
    static CreateCommunicationForm prefilled(String title, String content, CommunicationCategory category,
            AudienceType audience, Set<UUID> selectedIds) {
        CreateCommunicationForm empty = empty();
        return new CreateCommunicationForm(title, content,
                category != null ? category : empty.category(),
                audience != null ? audience : empty.audience(),
                null, Set.of(), empty.communicationId(), selectedIds, ContentFormat.PLAIN);
    }

    /**
     * Stessi dati con un nuovo identificativo, per inviare come nuova comunicazione ciò che il Banco ha riscritto.
     *
     * @return copia del form con un id appena generato
     */
    CreateCommunicationForm withNewCommunicationId() {
        return new CreateCommunicationForm(title, content, category, audience, groupId, excludedIds, UUID.randomUUID(), selectedIds,
                contentFormat);
    }

    /**
     * Con la scelta «un gruppo» il gruppo è obbligatorio; con «operatori scelti» serve almeno una spunta.
     *
     * @param result esito della validazione a cui aggiungere l'errore
     */
    void validate(BindingResult result) {
        if (audience == AudienceType.GRUPPO && groupId == null) {
            result.rejectValue("groupId", "NotNull", "Scegli il gruppo");
        }
        if (audience == AudienceType.OPERATORI_SCELTI && selectedIds.isEmpty()) {
            result.rejectValue("selectedIds", "NotEmpty", "Spunta almeno un operatore");
        }
        if (audience == AudienceType.OPT_SCELTE && selectedIds.isEmpty()) {
            result.rejectValue("selectedIds", "NotEmpty", "Spunta almeno un'OPT");
        }
    }

    /**
     * True se i destinatari sono spuntati uno per uno: solo allora contano {@code selectedIds}.
     *
     * @return true per operatori o OPT scelti
     */
    boolean choosesOneByOne() {
        return audience == AudienceType.OPERATORI_SCELTI || audience == AudienceType.OPT_SCELTE;
    }
}
