package picus.communications.domain;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/**
 * Formati di documento ammessi per gli allegati alle comunicazioni (US-13, AC 1: PDF, DOCX, XLSX).
 * Verifica sia l'estensione del file sia la firma binaria (magic bytes) per evitare file camuffati.
 */
public enum AllowedAttachmentFormat {

    PDF(".pdf", "application/pdf", Set.of("application/pdf")),
    DOCX(".docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/octet-stream", "application/zip")),
    XLSX(".xlsx",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            Set.of("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream", "application/zip"));

    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] ZIP_MAGIC = new byte[] {0x50, 0x4B, 0x03, 0x04};

    private final String extension;
    private final String canonicalContentType;
    private final Set<String> acceptedContentTypes;

    AllowedAttachmentFormat(String extension, String canonicalContentType, Set<String> acceptedContentTypes) {
        this.extension = extension;
        this.canonicalContentType = canonicalContentType;
        this.acceptedContentTypes = acceptedContentTypes;
    }

    public String getCanonicalContentType() {
        return canonicalContentType;
    }

    /**
     * Risolve e valida il formato a partire da nome file, content-type e intestazione binaria.
     *
     * @param fileName nome del file sanitizzato
     * @param declaredContentType content-type inviato dal client (facoltativo)
     * @param content byte del file
     * @return il formato riconosciuto
     * @throws InvalidAttachmentException se estensione, MIME o firma binaria non corrispondono a PDF, DOCX o XLSX
     */
    public static AllowedAttachmentFormat resolveAndValidate(
            String fileName, String declaredContentType, byte[] content) {
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        AllowedAttachmentFormat matched = null;
        for (AllowedAttachmentFormat format : values()) {
            if (lowerName.endsWith(format.extension)) {
                matched = format;
                break;
            }
        }
        if (matched == null) {
            throw new InvalidAttachmentException(
                    "Formato file non consentito per '" + fileName + "'. Formati ammessi: PDF, DOCX, XLSX.");
        }
        if (declaredContentType != null && !declaredContentType.isBlank()) {
            String normalizedMime = declaredContentType.trim().toLowerCase(Locale.ROOT);
            int semicolon = normalizedMime.indexOf(';');
            if (semicolon > 0) {
                normalizedMime = normalizedMime.substring(0, semicolon).trim();
            }
            if (!matched.acceptedContentTypes.contains(normalizedMime)) {
                throw new InvalidAttachmentException(
                        "Tipo MIME non coerente con l'estensione per '" + fileName + "'.");
            }
        }
        if (!matched.matchesMagicBytes(content)) {
            throw new InvalidAttachmentException(
                    "Il contenuto del file '" + fileName + "' non corrisponde a un documento " + matched.name() + " valido.");
        }
        return matched;
    }

    private boolean matchesMagicBytes(byte[] content) {
        if (this == PDF) {
            return startsWith(content, PDF_MAGIC);
        }
        return startsWith(content, ZIP_MAGIC);
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data == null || data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}