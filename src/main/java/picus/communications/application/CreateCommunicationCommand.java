package picus.communications.application;

import picus.communications.domain.ContentFormat;
import picus.communications.domain.AudienceType;
import picus.communications.domain.CommunicationCategory;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Dati di un invio del Banco (US-12a, US-13, US-24 AC 3).
 *
 * @param title oggetto
 * @param content testo
 * @param audience a chi mandarla (ADR-010 §2)
 * @param groupId gruppo scelto, solo se {@code audience} è {@link AudienceType#GRUPPO}
 * @param excludedIds destinatari da togliere da questo invio, anche vuoto
 * @param category tipologia della comunicazione
 * @param authorAccountId account del Banco che la invia
 * @param attachments allegati caricati durante la composizione (PDF, DOCX, XLSX; max 10 MB ciascuno)
 * @param communicationId identificativo scelto all'apertura del form, rende l'invio idempotente; {@code null} ne genera uno nuovo
 * @param selectedIds operatori spuntati, solo se {@code audience} è {@link AudienceType#OPERATORI_SCELTI} (US-18 AC 2); mai {@code null}
 * @param contentFormat formato del testo (ADR-012): {@link ContentFormat#HTML} viene pulito dal servizio; {@code null} vale testo semplice
 */
public record CreateCommunicationCommand(
        String title,
        String content,
        AudienceType audience,
        UUID groupId,
        Set<UUID> excludedIds,
        CommunicationCategory category,
        UUID authorAccountId,
        List<AttachmentUpload> attachments,
        UUID communicationId,
        Set<UUID> selectedIds,
        ContentFormat contentFormat
) {
    public CreateCommunicationCommand {
        attachments = attachments == null ? List.of() : List.copyOf(attachments);
        selectedIds = selectedIds == null ? Set.of() : Set.copyOf(selectedIds);
        contentFormat = contentFormat == null ? ContentFormat.PLAIN : contentFormat;
    }

    /**
     * Comando con testo semplice, come prima del testo formattato (ADR-012).
     *
     * @param title oggetto
     * @param content testo semplice
     * @param audience scelta dei destinatari
     * @param groupId lista scelta, se la scelta è una lista
     * @param excludedIds destinatari esclusi da questo invio
     * @param category tipologia
     * @param authorAccountId autore
     * @param attachments allegati
     * @param communicationId id dell'invio, per riconoscere i doppioni
     * @param selectedIds operatori scelti uno per uno
     */
    public CreateCommunicationCommand(
            String title,
            String content,
            AudienceType audience,
            UUID groupId,
            Set<UUID> excludedIds,
            CommunicationCategory category,
            UUID authorAccountId,
            List<AttachmentUpload> attachments,
            UUID communicationId,
            Set<UUID> selectedIds
    ) {
        this(title, content, audience, groupId, excludedIds, category, authorAccountId, attachments, communicationId,
            selectedIds, ContentFormat.PLAIN);
    }

    public CreateCommunicationCommand(
            String title,
            String content,
            AudienceType audience,
            UUID groupId,
            Set<UUID> excludedIds,
            CommunicationCategory category,
            UUID authorAccountId,
            List<AttachmentUpload> attachments,
            UUID communicationId
    ) {
        this(title, content, audience, groupId, excludedIds, category, authorAccountId, attachments, communicationId, Set.of());
    }

    public CreateCommunicationCommand(
            String title,
            String content,
            AudienceType audience,
            UUID groupId,
            Set<UUID> excludedIds,
            CommunicationCategory category,
            UUID authorAccountId,
            List<AttachmentUpload> attachments
    ) {
        this(title, content, audience, groupId, excludedIds, category, authorAccountId, attachments, null, Set.of());
    }

    public CreateCommunicationCommand(
            String title,
            String content,
            AudienceType audience,
            UUID groupId,
            Set<UUID> excludedIds,
            CommunicationCategory category,
            UUID authorAccountId
    ) {
        this(title, content, audience, groupId, excludedIds, category, authorAccountId, List.of(), null, Set.of());
    }
}