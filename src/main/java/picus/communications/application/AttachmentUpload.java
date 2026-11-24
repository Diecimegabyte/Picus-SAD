package picus.communications.application;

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
}