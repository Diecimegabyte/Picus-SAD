package picus.communications.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import picus.communications.domain.CommunicationCategory;

/**
 * Dettaglio di una comunicazione per il destinatario (US-12b AC 3, US-14): oggetto, testo, mittente, data,
 * allegati, apertura e conferma di lettura.
 *
 * @param id identificativo
 * @param title oggetto
 * @param content testo
 * @param sender mittente
 * @param category tipologia
 * @param sentAt data di invio
 * @param openedAt prima apertura del destinatario, {@code null} se non ancora aperta
 * @param confirmedAt prima conferma di lettura (US-14), {@code null} se non ancora confermata
 * @param attachments allegati
 */
public record InboxDetailView(UUID id, String title, String content, String sender, CommunicationCategory category,
        Instant sentAt, Instant openedAt, Instant confirmedAt, List<AttachmentMetadata> attachments) {

    public InboxDetailView {
        attachments = attachments == null ? List.of() : List.copyOf(attachments);
    }
}
