package picus.communications.application;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.api.RecipientGroupSummaryView;
import picus.communications.api.ResolvedRecipientView;
import picus.communications.domain.AudienceType;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationAttachment;
import picus.communications.domain.CommunicationAttachmentRepository;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.CommunicationRepository;
import picus.communications.domain.RecipientKind;
import picus.communications.domain.RecipientGroupType;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;

/**
 * Invio e consultazione delle comunicazioni istituzionali e dei relativi allegati (US-12, US-13, US-24 AC 3).
 */
@Slf4j
@Service
public class CommunicationService {

    private final CommunicationRepository communicationRepository;
    private final RecipientResolver recipientResolver;
    private final RecipientGroupService recipientGroupService;
    private final CommunicationAttachmentRepository attachmentRepository;
    private final IdentityQueryService identityQueryService;
    private final CommunicationRecipientRepository recipientRepository;
    private final CommunicationAccessPolicy accessPolicy;
    private final Clock clock;

    @Autowired
    public CommunicationService(
            CommunicationRepository communicationRepository,
            RecipientResolver recipientResolver,
            RecipientGroupService recipientGroupService,
            CommunicationAttachmentRepository attachmentRepository,
            IdentityQueryService identityQueryService,
            CommunicationRecipientRepository recipientRepository,
            CommunicationAccessPolicy accessPolicy,
            Clock clock) {
        this.communicationRepository = communicationRepository;
        this.recipientResolver = recipientResolver;
        this.recipientGroupService = recipientGroupService;
        this.attachmentRepository = attachmentRepository;
        this.identityQueryService = identityQueryService;
        this.recipientRepository = recipientRepository;
        this.accessPolicy = accessPolicy;
        this.clock = clock;
    }

    /** Costruttore di compatibilità per i test unitari che guardano solo la comunicazione salvata. */
    CommunicationService(
            CommunicationRepository communicationRepository,
            RecipientResolver recipientResolver,
            RecipientGroupService recipientGroupService,
            Clock clock) {
        this(communicationRepository, recipientResolver, recipientGroupService, null, null, null, null, clock);
    }

    /**
     * Invia una comunicazione: risolve i destinatari, valida gli eventuali allegati (US-13) e salva
     * comunicazione, righe dei destinatari (snapshot, ADR-010 §1) e allegati nella stessa transazione.
     *
     * @param command dati dell'invio
     * @return identificativo della comunicazione
     * @throws IllegalArgumentException se manca il gruppo, non resta nessun destinatario o un allegato non è valido
     */
    @Transactional
    public UUID createCommunication(CreateCommunicationCommand command) {
        RecipientResolver.ResolvedAudience audience =
                recipientResolver.resolve(command.audience(), command.groupId(), command.excludedIds());

        UUID communicationId = UUID.randomUUID();
        List<CommunicationAttachment> validatedAttachments = validateAttachments(
                communicationId, command.attachments(), command.authorAccountId());

        Communication communication = new Communication(
                communicationId,
                command.title(),
                command.content(),
                audience.storedType(),
                audience.organizationIds(),
                audience.operatorIds(),
                audience.label(),
                command.category(),
                command.authorAccountId(),
                Instant.now(clock)
        );
        communicationRepository.save(communication);
        if (recipientRepository != null) {
            // Snapshot: chi deve ricevere la comunicazione si fissa adesso, con il nome di oggi.
            for (ResolvedRecipientView r : audience.recipients()) {
                recipientRepository.save(new CommunicationRecipient(communicationId,
                        r.recipientType() == picus.communications.api.RecipientGroupType.OPT ? RecipientKind.OPT : RecipientKind.OPERATORE,
                        r.recipientId(), r.displayName()));
            }
        }
        for (CommunicationAttachment attachment : validatedAttachments) {
            attachmentRepository.save(attachment);
        }
        return communication.getId();
    }

    /**
     * Recupera un allegato per il download lato Banco, verificando che appartenga alla comunicazione indicata (US-13, ADR-010 §6).
     */
    @Transactional(readOnly = true)
    public Optional<AttachmentDownload> downloadAttachmentForBanco(UUID communicationId, UUID attachmentId) {
        if (communicationId == null || attachmentId == null || attachmentRepository == null || identityQueryService == null) {
            return Optional.empty();
        }
        CurrentUser user = identityQueryService.currentUser();
        if (user == null || user.role() != UserRole.OPERATORE_BANCO) {
            return Optional.empty();
        }
        if (communicationRepository.findById(communicationId).isEmpty()) {
            return Optional.empty();
        }
        return attachmentRepository.findByIdAndCommunicationId(attachmentId, communicationId)
                .map(CommunicationService::toAttachmentDownload);
    }

    /**
     * Recupera un allegato per il download lato destinatario, verificando che l'utente sia destinatario
     * effettivo della comunicazione e che l'allegato appartenga a essa (US-13, ADR-010 §6).
     */
    @Transactional(readOnly = true)
    public Optional<AttachmentDownload> downloadAttachmentForRecipient(UUID communicationId, UUID attachmentId) {
        if (communicationId == null || attachmentId == null || attachmentRepository == null || accessPolicy == null) {
            return Optional.empty();
        }
        // Stessa regola dell'area comunicazioni (ADR-010 §4): serve la riga destinatario dell'utente.
        if (accessPolicy.recipientRow(communicationId).isEmpty()) {
            log.warn("Download allegato negato o comunicazione assente: communicationId={}, attachmentId={}",
                    communicationId, attachmentId);
            return Optional.empty();
        }
        return attachmentRepository.findByIdAndCommunicationId(attachmentId, communicationId)
                .map(CommunicationService::toAttachmentDownload);
    }

    /**
     * Per ogni scelta possibile nel form di invio, i destinatari che il Banco può escludere.
     */
    @Transactional(readOnly = true)
    public Map<String, List<ResolvedRecipientView>> recipientsByChoice() {
        Map<String, List<ResolvedRecipientView>> result = new LinkedHashMap<>();
        result.put(AudienceType.TUTTE_LE_OPT.name(), recipientResolver.candidates(AudienceType.TUTTE_LE_OPT, null));
        result.put(AudienceType.TUTTI_GLI_OPERATORI.name(), recipientResolver.candidates(AudienceType.TUTTI_GLI_OPERATORI, null));
        for (RecipientGroupSummaryView group : recipientGroupService.listAllGroups()) {
            result.put(group.id().toString(), recipientResolver.candidates(AudienceType.GRUPPO, group.id()));
        }
        return result;
    }

    /**
     * Comunicazioni ricevute da un'OPT: quelle che hanno la sua riga destinatario (snapshot all'invio).
     *
     * @param organizationId organizzazione dell'OPT
     * @return comunicazioni dalla più recente
     */
    @Transactional(readOnly = true)
    public List<CommunicationSummaryView> listForOrganization(UUID organizationId) {
        return toSummaryViews(receivedBy(RecipientKind.OPT, organizationId));
    }

    /**
     * Comunicazioni ricevute da un operatore pagato dal Banco: quelle che hanno la sua riga destinatario.
     *
     * @param operatorAccountId account dell'operatore
     * @return comunicazioni dalla più recente
     */
    @Transactional(readOnly = true)
    public List<CommunicationSummaryView> listForOperator(UUID operatorAccountId) {
        return toSummaryViews(receivedBy(RecipientKind.OPERATORE, operatorAccountId));
    }

    private List<Communication> receivedBy(RecipientKind kind, UUID recipientId) {
        if (recipientRepository == null || recipientId == null) {
            return List.of();
        }
        List<UUID> ids = recipientRepository.findByRecipientKindAndRecipientId(kind, recipientId).stream()
                .map(CommunicationRecipient::getCommunicationId).toList();
        return communicationRepository.findAllByIds(ids);
    }

    @Transactional(readOnly = true)
    public List<CommunicationSummaryView> listForRecipientGroup(RecipientGroupType recipientGroup) {
        return toSummaryViews(communicationRepository.findByRecipientGroupIn(Set.of(recipientGroup)));
    }

    @Transactional(readOnly = true)
    public List<CommunicationSummaryView> listAllForBanco() {
        return toSummaryViews(communicationRepository.findByRecipientGroupIn(Set.of(RecipientGroupType.values())));
    }

    private List<CommunicationAttachment> validateAttachments(
            UUID communicationId, List<AttachmentUpload> uploads, UUID authorAccountId) {
        if (uploads == null || uploads.isEmpty()) {
            return List.of();
        }
        if (attachmentRepository == null) {
            throw new IllegalStateException("Repository allegati non configurato.");
        }
        List<CommunicationAttachment> entities = new ArrayList<>(uploads.size());
        for (AttachmentUpload upload : uploads) {
            if (upload == null) {
                throw new IllegalArgumentException("Allegato nullo non consentito.");
            }
            entities.add(new CommunicationAttachment(
                    communicationId,
                    upload.originalFileName(),
                    upload.contentType(),
                    upload.content(),
                    authorAccountId));
        }
        return entities;
    }

    private List<CommunicationSummaryView> toSummaryViews(List<Communication> communications) {
        if (communications.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<AttachmentMetadata>> attachmentsByComm = Map.of();
        if (attachmentRepository != null) {
            List<UUID> commIds = communications.stream().map(Communication::getId).toList();
            attachmentsByComm = attachmentRepository.findByCommunicationIdInOrderByUploadedAtAscIdAsc(commIds).stream()
                    .map(CommunicationService::toAttachmentMetadata)
                    .collect(Collectors.groupingBy(AttachmentMetadata::communicationId));
        }
        Map<UUID, List<AttachmentMetadata>> grouped = attachmentsByComm;
        return communications.stream()
                .map(c -> new CommunicationSummaryView(
                        c.getId(),
                        c.getTitle(),
                        c.getContent(),
                        c.getRecipientGroup(),
                        c.getTargetOrganizationIds(),
                        c.getAudienceLabel(),
                        c.getCategory(),
                        c.getCreatedAt(),
                        grouped.getOrDefault(c.getId(), List.of())
                ))
                .toList();
    }

    static AttachmentMetadata toAttachmentMetadata(CommunicationAttachmentRepository.Summary attachment) {
        return new AttachmentMetadata(
                attachment.getId(),
                attachment.getCommunicationId(),
                attachment.getFileName(),
                attachment.getContentType(),
                attachment.getSizeBytes(),
                attachment.getUploadedAt());
    }

    private static AttachmentDownload toAttachmentDownload(CommunicationAttachment attachment) {
        return new AttachmentDownload(
                attachment.getId(),
                attachment.getFileName(),
                attachment.getContentType(),
                attachment.getSizeBytes(),
                attachment.getContent());
    }
}