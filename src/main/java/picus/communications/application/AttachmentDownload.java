package picus.communications.application;

import java.util.Arrays;
import java.util.Objects;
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

    // Il record confronterebbe il riferimento all'array: qui conta il contenuto (#241).
    @Override
    public boolean equals(Object other) {
        return other instanceof AttachmentDownload o
                && sizeBytes == o.sizeBytes
                && Objects.equals(id, o.id)
                && Objects.equals(fileName, o.fileName)
                && Objects.equals(contentType, o.contentType)
                && Arrays.equals(content, o.content);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(id, fileName, contentType, sizeBytes) + Arrays.hashCode(content);
    }

    /** Solo i metadati: il contenuto del file può avere dati personali (QS-03). */
    @Override
    public String toString() {
        return "AttachmentDownload[id=" + id + ", fileName=" + fileName + ", contentType=" + contentType
                + ", sizeBytes=" + sizeBytes + ", content=" + content.length + " byte]";
    }
}