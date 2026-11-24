package picus.communications.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Righe dei destinatari delle comunicazioni (ADR-010 §1). Ogni lettura parte da un destinatario
 * preciso: non esiste una lettura «di tutti» per i destinatari.
 */
public interface CommunicationRecipientRepository {

    CommunicationRecipient save(CommunicationRecipient recipient);

    /**
     * Righe di un destinatario: la sua area comunicazioni.
     *
     * @param recipientKind OPT o operatore
     * @param recipientId organizzazione o account
     * @return righe del destinatario, in nessun ordine
     */
    List<CommunicationRecipient> findByRecipientKindAndRecipientId(RecipientKind recipientKind, UUID recipientId);

    /**
     * Riga di un destinatario per una comunicazione: se manca, la comunicazione non è sua.
     *
     * @param communicationId comunicazione
     * @param recipientKind OPT o operatore
     * @param recipientId organizzazione o account
     * @return la riga, oppure vuoto
     */
    Optional<CommunicationRecipient> findByCommunicationIdAndRecipientKindAndRecipientId(
            UUID communicationId, RecipientKind recipientKind, UUID recipientId);

    /**
     * Quante comunicazioni il destinatario non ha ancora aperto (badge del menu).
     *
     * @param recipientKind OPT o operatore
     * @param recipientId organizzazione o account
     * @return numero di righe senza apertura
     */
    long countByRecipientKindAndRecipientIdAndOpenedAtIsNull(RecipientKind recipientKind, UUID recipientId);

    /**
     * Registra la prima apertura con un aggiornamento condizionale atomico (ADR-010 §1): tocca la riga solo
     * se l'apertura manca, quindi una seconda apertura o una richiesta concorrente non cambia autore e data.
     *
     * @param recipientRowId riga del destinatario
     * @param openedAt istante dell'apertura
     * @param accountId account che apre
     * @return 1 se l'apertura è stata registrata adesso, 0 se c'era già
     */
    int markOpened(UUID recipientRowId, Instant openedAt, UUID accountId);
}
