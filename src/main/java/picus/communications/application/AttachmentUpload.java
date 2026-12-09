package picus.communications.application;

import java.util.Arrays;
import java.util.Objects;

/**
 * Dati di un singolo file caricato durante la composizione di una comunicazione (US-13).
 *
 * @param originalFileName nome originale del file inviato dal browser
 * @param contentType tipo MIME dichiarato dal client
 * @param sizeBytes dimensione in byte del file
 * @param content contenuto binario del file
 */
public record AttachmentUpload(
        String originalFileName,
        String contentType,
        long sizeBytes,
        byte[] content) {

    public AttachmentUpload {
        content = content == null ? new byte[0] : content.clone();
    }

    @Override
    public byte[] content() {
        return content.clone();
    }

    // Il record confronterebbe il riferimento all'array: qui conta il contenuto (#241).
    @Override
    public boolean equals(Object other) {
        return other instanceof AttachmentUpload o
                && sizeBytes == o.sizeBytes
                && Objects.equals(originalFileName, o.originalFileName)
                && Objects.equals(contentType, o.contentType)
                && Arrays.equals(content, o.content);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(originalFileName, contentType, sizeBytes) + Arrays.hashCode(content);
    }

    /** Solo i metadati: il contenuto del file può avere dati personali (QS-03). */
    @Override
    public String toString() {
        return "AttachmentUpload[originalFileName=" + originalFileName + ", contentType=" + contentType
                + ", sizeBytes=" + sizeBytes + ", content=" + content.length + " byte]";
    }
}