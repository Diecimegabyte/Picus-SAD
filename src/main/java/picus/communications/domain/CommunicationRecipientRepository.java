package picus.communications.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Righe dei destinatari delle comunicazioni (ADR-010 §1). Le letture dei destinatari partono sempre da un
 * destinatario preciso; le letture per comunicazione servono solo al Banco per le statistiche di lettura (US-14).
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

    /**
     * Registra la prima conferma di lettura con un aggiornamento condizionale atomico (ADR-010 §1, US-14): tocca
     * la riga solo se la conferma manca, quindi un secondo POST o uno concorrente non cambia autore e data.
     *
     * @param recipientRowId riga del destinatario
     * @param confirmedAt istante della conferma
     * @param accountId account che conferma
     * @return 1 se la conferma è stata registrata adesso, 0 se c'era già
     */
    int markConfirmed(UUID recipientRowId, Instant confirmedAt, UUID accountId);

    /**
     * Rilegge una riga dopo un aggiornamento condizionale.
     *
     * @param recipientRowId riga del destinatario
     * @return la riga, oppure vuoto
     */
    Optional<CommunicationRecipient> findById(UUID recipientRowId);

    /**
     * Tutti i destinatari di una comunicazione: registro di lettura per il Banco (US-14).
     *
     * @param communicationId comunicazione
     * @return righe dei destinatari, ordinate per nome
     */
    List<CommunicationRecipient> findByCommunicationIdOrderByDisplayNameAsc(UUID communicationId);

    /**
     * I destinatari di più comunicazioni, per le percentuali di lettura nell'elenco del Banco (US-14).
     *
     * @param communicationIds comunicazioni
     * @return righe dei destinatari, in nessun ordine
     */
    List<CommunicationRecipient> findByCommunicationIdIn(Collection<UUID> communicationIds);

    /** Ricevute istituzionali aperte o confermate dall'account, da anonimizzare mantenendo gli istanti. */
    List<CommunicationRecipient> findByOpenedByAccountIdOrConfirmedByAccountId(UUID openedByAccountId, UUID confirmedByAccountId);
}
