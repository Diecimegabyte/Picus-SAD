package picus.communications.domain;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Documento allegato a una comunicazione istituzionale del Banco (US-13).
 *
 * <p>Vincoli di dominio:
 * <ul>
 *   <li>formati ammessi: PDF, DOCX, XLSX;</li>
 *   <li>dimensione massima per singolo allegato: 10 MB ({@value #MAX_FILE_SIZE_BYTES} byte);</li>
 *   <li>file non vuoto e nome sanitizzato contro path traversal.</li>
 * </ul>
 */
@Entity
@Table(name = "communication_attachments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CommunicationAttachment {

    /** Limite massimo per singolo allegato: 10 MB (US-13, AC 1). */
    public static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;

    @Id
    private UUID id;

    @Column(name = "communication_id", nullable = false, updatable = false)
    private UUID communicationId;

    @Column(name = "file_name", nullable = false, updatable = false, length = 255)
    private String fileName;

    @Column(name = "content_type", nullable = false, updatable = false, length = 120)
    private String contentType;

    @Column(name = "size_bytes", nullable = false, updatable = false)
    private long sizeBytes;

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "content", nullable = false, updatable = false)
    private byte[] content;

    @Column(name = "uploaded_by", nullable = false, updatable = false)
    private UUID uploadedBy;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;

    /**
     * Crea un allegato validando nome file, dimensione (1 byte .. 10 MB) e formato (PDF, DOCX, XLSX).
     *
     * @param communicationId identificativo della comunicazione
     * @param originalFileName nome originale del file
     * @param declaredContentType tipo MIME dichiarato
     * @param content contenuto binario
     * @param uploadedBy identificativo dell'utente del Banco che carica il documento
     */
    public CommunicationAttachment(
            UUID communicationId,
            String originalFileName,
            String declaredContentType,
            byte[] content,
            UUID uploadedBy) {
        this.id = UUID.randomUUID();
        this.communicationId = Objects.requireNonNull(communicationId, "L'identificativo della comunicazione è obbligatorio");
        this.uploadedBy = Objects.requireNonNull(uploadedBy, "L'autore del caricamento è obbligatorio");
        this.fileName = sanitizeFileName(originalFileName);
        if (content == null || content.length == 0) {
            throw new InvalidAttachmentException("Il file '" + this.fileName + "' è vuoto.");
        }
        if (content.length > MAX_FILE_SIZE_BYTES) {
            throw new InvalidAttachmentException(
                    "Il file '" + this.fileName + "' supera la dimensione massima consentita di 10 MB.");
        }
        AllowedAttachmentFormat format = AllowedAttachmentFormat.resolveAndValidate(
                this.fileName, declaredContentType, content);
        this.contentType = format.getCanonicalContentType();
        this.sizeBytes = content.length;
        this.content = content.clone();
        this.uploadedAt = Instant.now();
    }

    public byte[] getContent() {
        return content == null ? new byte[0] : content.clone();
    }

    private static String sanitizeFileName(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            throw new InvalidAttachmentException("Il nome del file allegato è obbligatorio.");
        }
        String normalized = rawName.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
        baseName = baseName.trim();
        if (baseName.isEmpty() || baseName.equals(".") || baseName.equals("..") || baseName.contains("..")) {
            throw new InvalidAttachmentException("Nome file non valido.");
        }
        if (baseName.length() > 255) {
            throw new InvalidAttachmentException("Il nome del file supera i 255 caratteri.");
        }
        return baseName;
    }
}