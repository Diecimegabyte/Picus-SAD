package picus.communications.application;

import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.RecipientKind;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;

/**
 * Unica regola di visibilità delle comunicazioni per i destinatari (ADR-010 §4).
 *
 * <p>Un utente vede una comunicazione se esiste una riga destinatario con (OPT, la sua organizzazione)
 * oppure (operatore, il suo account). Identità e organizzazione vengono da {@link IdentityQueryService},
 * mai da parametri del client. Gli altri ruoli non hanno un'area comunicazioni.
 */
@Component
@RequiredArgsConstructor
class CommunicationAccessPolicy {

    private final IdentityQueryService identity;
    private final CommunicationRecipientRepository recipients;

    /** Destinatario corrispondente all'utente autenticato. */
    record RecipientKey(RecipientKind kind, UUID id, UUID accountId) {
    }

    /**
     * Il destinatario che l'utente corrente rappresenta.
     *
     * @return OPT con la sua organizzazione oppure operatore con il suo account; vuoto per gli altri ruoli
     */
    Optional<RecipientKey> currentRecipient() {
        CurrentUser user = identity.currentUser();
        if (user.role() == UserRole.OPERATORE_OPT && user.organizationId() != null) {
            return Optional.of(new RecipientKey(RecipientKind.OPT, user.organizationId(), user.userId()));
        }
        if (user.role() == UserRole.OPERATORE_PAGATO_DAL_BANCO) {
            return Optional.of(new RecipientKey(RecipientKind.OPERATORE, user.userId(), user.userId()));
        }
        return Optional.empty();
    }

    /**
     * La riga destinatario dell'utente corrente per una comunicazione.
     *
     * @param communicationId comunicazione
     * @return la riga, oppure vuoto se la comunicazione non esiste o non è sua (404 uniforme)
     */
    Optional<CommunicationRecipient> recipientRow(UUID communicationId) {
        if (communicationId == null) {
            return Optional.empty();
        }
        return currentRecipient().flatMap(key ->
            recipients.findByCommunicationIdAndRecipientKindAndRecipientId(communicationId, key.kind(), key.id()));
    }
}
