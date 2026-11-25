package picus.communications.application;

import java.time.Instant;
import java.util.UUID;
import picus.communications.domain.CommunicationCategory;

/**
 * Una comunicazione nell'area del destinatario.
 *
 * @param id identificativo
 * @param title oggetto
 * @param excerpt inizio del testo, al massimo una riga
 * @param category tipologia
 * @param sentAt data di invio
 * @param opened {@code true} dopo la prima apertura da parte del destinatario
 * @param confirmed {@code true} dopo la conferma di lettura (US-14)
 * @param attachmentCount numero di allegati
 */
public record InboxItemView(UUID id, String title, String excerpt, CommunicationCategory category, Instant sentAt,
        boolean opened, boolean confirmed, int attachmentCount) {
}
