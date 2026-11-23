package picus.communications.domain;

import java.util.UUID;

/**
 * Eccezione di dominio sollevata quando un gruppo di destinatari non viene trovato.
 */
public class RecipientGroupNotFoundException extends RuntimeException {

    private final UUID groupId;

    public RecipientGroupNotFoundException(UUID groupId) {
        super("Gruppo di destinatari non trovato: " + groupId);
        this.groupId = groupId;
    }

    public UUID getGroupId() {
        return groupId;
    }
}
