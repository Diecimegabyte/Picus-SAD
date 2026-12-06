package picus.identity.api;

import java.util.Set;
import java.util.UUID;

/**
 * Avviso email per gli account destinatari. I moduli passano solo i loro identificativi e il testo
 * destinato alla mail. Identity risolve gli indirizzi e consegna l'avviso dopo il commit.
 */
public record AccountMailNotice(UUID eventId, Set<UUID> optOrganizationIds, Set<UUID> operatorAccountIds,
        String subject, String text, String path) {

    public AccountMailNotice {
        optOrganizationIds = Set.copyOf(optOrganizationIds);
        operatorAccountIds = Set.copyOf(operatorAccountIds);
    }
}
