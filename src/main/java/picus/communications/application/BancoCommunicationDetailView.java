package picus.communications.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import picus.communications.domain.CommunicationCategory;

/**
 * Dettaglio di una comunicazione inviata, per il Banco (US-12a, US-14): contenuto, percentuale di lettura,
 * destinatari che non hanno ancora confermato e registro completo di aperture e conferme.
 *
 * @param id identificativo
 * @param title oggetto
 * @param content testo
 * @param audienceLabel a chi è stata mandata, come scelto all'invio
 * @param category tipologia
 * @param sentAt data di invio
 * @param attachments allegati
 * @param stats conteggi di lettura
 * @param missing destinatari che non hanno ancora confermato, per nome
 * @param receipts registro di lettura di tutti i destinatari, per nome
 * @param richText true se il testo è formattato e già pulito (ADR-012): il template lo mostra senza escape
 */
public record BancoCommunicationDetailView(UUID id, String title, String content, String audienceLabel,
        CommunicationCategory category, Instant sentAt, List<AttachmentMetadata> attachments, ReadingStats stats,
        List<ReadReceiptView> missing, List<ReadReceiptView> receipts, boolean richText) {

    /**
     * Dettaglio con testo semplice.
     *
     * @param id identificativo
     * @param title oggetto
     * @param content testo semplice
     * @param audienceLabel destinatari
     * @param category tipologia
     * @param sentAt data di invio
     * @param attachments allegati
     * @param stats conteggi di lettura
     * @param missing chi non ha confermato
     * @param receipts registro di lettura
     */
    public BancoCommunicationDetailView(UUID id, String title, String content, String audienceLabel,
            CommunicationCategory category, Instant sentAt, List<AttachmentMetadata> attachments, ReadingStats stats,
            List<ReadReceiptView> missing, List<ReadReceiptView> receipts) {
        this(id, title, content, audienceLabel, category, sentAt, attachments, stats, missing, receipts, false);
    }

    public BancoCommunicationDetailView {
        attachments = attachments == null ? List.of() : List.copyOf(attachments);
        missing = missing == null ? List.of() : List.copyOf(missing);
        receipts = receipts == null ? List.of() : List.copyOf(receipts);
    }
}
