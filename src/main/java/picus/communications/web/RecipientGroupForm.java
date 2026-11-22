package picus.communications.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;
import org.springframework.validation.BindingResult;
import picus.communications.api.GroupCompositionType;
import picus.communications.api.RecipientGroupType;

/**
 * Dati del form di inserimento e modifica di un gruppo di destinatari (US-24, AC 1 e 2).
 *
 * @param name nome del gruppo
 * @param description descrizione facoltativa
 * @param targetType destinatari del gruppo: OPT oppure operatori pagati dal Banco
 * @param compositionType composizione per tipologia oppure a mano
 * @param filterTypology tipologia da includere, solo per la composizione per tipologia
 * @param memberIds destinatari spuntati, solo per la composizione a mano; mai {@code null}
 */
public record RecipientGroupForm(
        @NotBlank(message = "Inserisci il nome del gruppo")
        @Size(max = 150, message = "Il nome non può superare 150 caratteri") String name,
        @Size(max = 1000, message = "La descrizione non può superare 1000 caratteri") String description,
        @NotNull(message = "Scegli i destinatari del gruppo") RecipientGroupType targetType,
        @NotNull(message = "Scegli la composizione del gruppo") GroupCompositionType compositionType,
        String filterTypology,
        Set<UUID> memberIds) {

    /** Nessuna casella spuntata arriva come {@code null}: diventa un insieme vuoto. */
    public RecipientGroupForm {
        memberIds = memberIds == null ? Set.of() : Set.copyOf(memberIds);
    }

    /**
     * Form vuoto per un nuovo gruppo, con destinatari e composizione proposti.
     *
     * @param targetType destinatari proposti, {@code null} per le OPT
     * @param compositionType composizione proposta, {@code null} per tipologia
     * @return form da mostrare
     */
    static RecipientGroupForm empty(RecipientGroupType targetType, GroupCompositionType compositionType) {
        return new RecipientGroupForm(null, null,
            targetType != null ? targetType : RecipientGroupType.OPT,
            compositionType != null ? compositionType : GroupCompositionType.TIPOLOGIA,
            null, Set.of());
    }

    /**
     * Controlla il campo che dipende dalla composizione: la tipologia o almeno un destinatario.
     *
     * @param result esito della validazione a cui aggiungere gli errori
     */
    void validate(BindingResult result) {
        if (compositionType == GroupCompositionType.TIPOLOGIA && (filterTypology == null || filterTypology.isBlank())) {
            result.rejectValue("filterTypology", "NotBlank", "Scegli la tipologia da includere");
        } else if (compositionType == GroupCompositionType.MANUALE && memberIds.isEmpty()) {
            result.rejectValue("memberIds", "NotEmpty", "Spunta almeno un destinatario");
        }
    }
}
