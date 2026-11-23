package picus.communications.application;

import java.util.UUID;

/**
 * Contenuto completo di un allegato pronto per il download da parte di un destinatario autorizzato (US-13).
 */
public record AttachmentDownload(
        UUID id,
        String fileName,
        String contentType,
        long sizeBytes,
        byte[] content) {

    public AttachmentDownload {
        content = content == null ? new byte[0] : content.clone();
    }

    @Override
    public byte[] content() {
        return content.clone();
    }
}