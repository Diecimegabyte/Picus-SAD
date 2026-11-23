package picus.communications.web;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;
import picus.communications.application.AttachmentDownload;
import picus.communications.application.CommunicationService;

/**
 * Endpoint HTTP per il download sicuro degli allegati delle comunicazioni (US-13, ADR-010 §6).
 */
@Controller
@RequiredArgsConstructor
public class CommunicationAttachmentController {

    private final CommunicationService communicationService;

    @GetMapping("/banco/communications/{communicationId}/attachments/{attachmentId}")
    @PreAuthorize("hasRole('OPERATORE_BANCO')")
    public ResponseEntity<Resource> downloadForBanco(
            @PathVariable UUID communicationId,
            @PathVariable UUID attachmentId) {
        AttachmentDownload file = communicationService.downloadAttachmentForBanco(communicationId, attachmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Allegato non trovato."));
        return toResponse(file);
    }

    @GetMapping("/communications/{communicationId}/attachments/{attachmentId}")
    @PreAuthorize("hasAnyRole('OPERATORE_OPT', 'OPERATORE_PAGATO_DAL_BANCO')")
    public ResponseEntity<Resource> downloadForRecipient(
            @PathVariable UUID communicationId,
            @PathVariable UUID attachmentId) {
        AttachmentDownload file = communicationService.downloadAttachmentForRecipient(communicationId, attachmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Allegato non trovato."));
        return toResponse(file);
    }

    private static ResponseEntity<Resource> toResponse(AttachmentDownload file) {
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.sizeBytes())
                .body(new ByteArrayResource(file.content()));
    }
}