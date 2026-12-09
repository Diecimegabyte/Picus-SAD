package picus.communications.application;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.api.RecipientGroupSummaryView;
import picus.communications.api.ResolvedRecipientView;
import picus.communications.domain.AudienceType;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationAttachment;
import picus.communications.domain.CommunicationAttachmentRepository;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.CommunicationRepository;
import picus.communications.domain.ContentFormat;
import picus.communications.domain.RecipientKind;
import picus.communications.domain.RecipientGroupType;
import picus.shared.domain.ItalianTaxCodeDetector;
import picus.identity.api.AccountMailNotice;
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
    private final ApplicationEventPublisher events;

    // Quantificatori possessivi: niente ricorsione a ogni ripetizione, nessun StackOverflowError (#240).
    static final Pattern POSSIBLE_CONTACT = Pattern.compile("@|(?:\\+?\\d[ .()-]*+){7,}+");

    @Autowired
    public CommunicationService(
            CommunicationRepository communicationRepository,
            RecipientResolver recipientResolver,
            RecipientGroupService recipientGroupService,
            CommunicationAttachmentRepository attachmentRepository,
            IdentityQueryService identityQueryService,
            CommunicationRecipientRepository recipientRepository,
            CommunicationAccessPolicy accessPolicy,
            Clock clock,
            ApplicationEventPublisher events) {
        this.communicationRepository = communicationRepository;
        this.recipientResolver = recipientResolver;
        this.recipientGroupService = recipientGroupService;
        this.attachmentRepository = attachmentRepository;
        this.identityQueryService = identityQueryService;
        this.recipientRepository = recipientRepository;
        this.accessPolicy = accessPolicy;
        this.clock = clock;
        this.events = events;
    }

    /**
     * Invia una comunicazione: risolve i destinatari, valida gli eventuali allegati (US-13) e salva
     * comunicazione, righe dei destinatari (snapshot, ADR-010 §1) e allegati nella stessa transazione.
     *
     * @param command dati dell'invio
     * @return identificativo della comunicazione
     * @throws IllegalArgumentException se manca il gruppo, non resta nessun destinatario o un allegato non è valido
     * @throws CommunicationIdConflictException se l'id è già salvato con dati diversi
     */
    @Transactional
    public UUID createCommunication(CreateCommunicationCommand command) {
        return createCommunication(command, true);
    }

    @Transactional
    UUID createCommunication(CreateCommunicationCommand command, boolean notifyByEmail) {
        UUID communicationId = command.communicationId() != null ? command.communicationId() : UUID.randomUUID();
        // Stesso id e stessi dati = stesso invio (doppio clic, reinvio dopo un timeout): non si crea una seconda comunicazione.
        if (isAlreadySent(command)) {
            return communicationId;
        }
        String content = checkedContent(command);
        RecipientResolver.ResolvedAudience audience =
                recipientResolver.resolve(command.audience(), command.groupId(), command.excludedIds(), command.selectedIds());

        List<CommunicationAttachment> validatedAttachments = validateAttachments(
                communicationId, command.attachments(), command.authorAccountId());

        Communication communication = new Communication(
                communicationId,
                command.title(),
                content,
                command.contentFormat(),
                audience.storedType(),
                audience.organizationIds(),
                audience.operatorIds(),
                audience.label(),
                command.category(),
                command.authorAccountId(),
                Instant.now(clock),
                fingerprintOf(command)
        );
        communicationRepository.save(communication);
        // Snapshot: chi deve ricevere la comunicazione si fissa adesso, con il nome di oggi.
        for (ResolvedRecipientView r : audience.recipients()) {
            recipientRepository.save(new CommunicationRecipient(communicationId,
                    r.recipientType() == picus.communications.api.RecipientGroupType.OPT ? RecipientKind.OPT : RecipientKind.OPERATORE,
                    r.recipientId(), r.displayName()));
        }
        for (CommunicationAttachment attachment : validatedAttachments) {
            attachmentRepository.save(attachment);
        }
        if (notifyByEmail && !audience.recipients().isEmpty()) {
            String title = communication.getTitle();
            String text = ItalianTaxCodeDetector.containsPossibleFiscalCode(title)
                    || POSSIBLE_CONTACT.matcher(title).find()
                    ? "Hai una nuova comunicazione. Accedi a PICUS per vedere l'oggetto."
                    : "Hai una nuova comunicazione: " + title;
            Set<UUID> optIds = audience.recipients().stream()
                    .filter(r -> r.recipientType() == picus.communications.api.RecipientGroupType.OPT)
                    .map(ResolvedRecipientView::recipientId).collect(Collectors.toSet());
            Set<UUID> operatorIds = audience.recipients().stream()
                    .filter(r -> r.recipientType() == picus.communications.api.RecipientGroupType.OPERATORE)
                    .map(ResolvedRecipientView::recipientId).collect(Collectors.toSet());
            events.publishEvent(new AccountMailNotice(communicationId, optIds, operatorIds,
                    "PICUS: nuova comunicazione", text, "/communications/" + communicationId));
        }
        return communication.getId();
    }

    /**
     * Dice se l'invio è la ripetizione di uno già salvato: stesso id e stessa impronta dei dati del form
     * (oggetto, testo, tipologia, autore, scelta dei destinatari, gruppo, esclusioni, nome, tipo e contenuto degli allegati).
     *
     * @param command dati dell'invio
     * @return {@code true} se è già salvato, {@code false} se l'id è nuovo o assente
     * @throws CommunicationIdConflictException se l'id è già salvato con dati diversi
     */
    @Transactional(readOnly = true)
    public boolean isAlreadySent(CreateCommunicationCommand command) {
        if (command.communicationId() == null) {
            return false;
        }
        return communicationRepository.findById(command.communicationId()).map(saved -> {
            // Si confronta la scelta del Banco, non i destinatari risolti: un retry identico resta tale anche se il gruppo cambia.
            if (!fingerprintOf(command).equals(saved.getSubmissionFingerprint())) {
                throw new CommunicationIdConflictException(command.communicationId());
            }
            return true;
        }).orElse(false);
    }

    private static String trimmed(String value) {
        return value == null ? null : value.trim();
    }

    /** Testo visibile massimo (ADR-012, punto 4). */
    static final int MAX_TEXT_LENGTH = 10_000;
    /** Contenuto salvato massimo, tag compresi (ADR-012, punto 4). */
    static final int MAX_STORED_LENGTH = 50_000;

    /**
     * Testo da salvare: il testo formattato passa dalla lista chiusa di tag (ADR-012); per entrambi i formati si
     * controllano lunghezza e assenza di codici fiscali sul testo senza tag (QS-03).
     */
    static String checkedContent(CreateCommunicationCommand command) {
        String raw = command.content() == null ? "" : command.content().trim();
        boolean rich = command.contentFormat() == ContentFormat.HTML;
        String stored = rich ? RichTextPolicy.sanitize(raw) : raw;
        String text = Communication.plainTextOf(stored, command.contentFormat());
        if (text.isBlank()) {
            throw new IllegalArgumentException("Scrivi il testo della comunicazione.");
        }
        if (text.length() > MAX_TEXT_LENGTH || stored.length() > MAX_STORED_LENGTH) {
            throw new IllegalArgumentException("Il testo è troppo lungo: al massimo " + MAX_TEXT_LENGTH + " caratteri.");
        }
        if (ItalianTaxCodeDetector.containsPossibleFiscalCode(text)) {
            throw new IllegalArgumentException("Il testo sembra contenere un codice fiscale: toglilo. "
                    + "Nelle comunicazioni non vanno dati personali degli assistiti.");
        }
        return stored;
    }

    /** SHA-256 dei dati del form, ogni campo preceduto dalla sua lunghezza perché campi adiacenti non si confondano. */
    static String fingerprintOf(CreateCommunicationCommand command) {
        List<String> parts = new ArrayList<>(List.of(
                String.valueOf(trimmed(command.title())),
                String.valueOf(trimmed(command.content())),
                (command.category() != null ? command.category() : CommunicationCategory.INSTITUTIONAL).name(),
                String.valueOf(command.authorAccountId()),
                String.valueOf(command.audience()),
                String.valueOf(command.groupId())));
        Set<UUID> excluded = command.excludedIds() == null ? Set.of() : command.excludedIds();
        parts.add(String.valueOf(excluded.size()));
        excluded.stream().map(UUID::toString).sorted().forEach(parts::add);
        parts.add(String.valueOf(command.selectedIds().size()));
        command.selectedIds().stream().map(UUID::toString).sorted().forEach(parts::add);
        if (command.contentFormat() == ContentFormat.HTML) {
            parts.add("HTML");
        }
        parts.add(String.valueOf(command.attachments().size()));
        for (AttachmentUpload attachment : command.attachments()) {
            parts.add(String.valueOf(attachment.originalFileName()));
            parts.add(String.valueOf(attachment.contentType()));
            parts.add(HexFormat.of().formatHex(sha256().digest(attachment.content())));
        }
        MessageDigest digest = sha256();
        for (String part : parts) {
            byte[] bytes = part.getBytes(StandardCharsets.UTF_8);
            digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
            digest.update(bytes);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 non disponibile", e);
        }
    }

    /**
     * Recupera un allegato per il download lato Banco, verificando che appartenga alla comunicazione indicata (US-13, ADR-010 §6).
     */
    @Transactional(readOnly = true)
    public Optional<AttachmentDownload> downloadAttachmentForBanco(UUID communicationId, UUID attachmentId) {
        if (communicationId == null || attachmentId == null) {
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
        if (communicationId == null || attachmentId == null) {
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
     * Operatori attivi che il Banco può spuntare con la scelta «operatori scelti uno per uno» (US-18 AC 2).
     *
     * @return operatori ordinati per nome
     */
    @Transactional(readOnly = true)
    public List<ResolvedRecipientView> selectableOperators() {
        return recipientResolver.candidates(AudienceType.OPERATORI_SCELTI, null);
    }

    /**
     * OPT che il Banco può spuntare con la scelta «OPT scelte una per una», per esempio per il promemoria di una
     * proposta senza risposta (US-29).
     *
     * @return OPT ordinate per nome
     */
    @Transactional(readOnly = true)
    public List<ResolvedRecipientView> selectableOpts() {
        return recipientResolver.candidates(AudienceType.OPT_SCELTE, null);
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
        if (recipientId == null) {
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

    /**
     * Dettaglio di una comunicazione inviata per il Banco, con percentuale di lettura, destinatari che non hanno
     * ancora confermato e registro di aperture e conferme (US-14, QS-09). Le statistiche contano solo le conferme.
     *
     * @param communicationId comunicazione
     * @return il dettaglio, oppure vuoto se la comunicazione non esiste
     */
    @Transactional(readOnly = true)
    public Optional<BancoCommunicationDetailView> detailForBanco(UUID communicationId) {
        if (communicationId == null) {
            return Optional.empty();
        }
        return communicationRepository.findById(communicationId).map(c -> {
            List<ReadReceiptView> receipts = recipientRepository
                    .findByCommunicationIdOrderByDisplayNameAsc(communicationId).stream()
                    .map(r -> new ReadReceiptView(r.getRecipientKind(), r.getDisplayName(), r.getOpenedAt(),
                            r.getConfirmedAt()))
                    .toList();
            List<AttachmentMetadata> files = attachmentRepository
                    .findByCommunicationIdOrderByUploadedAtAscIdAsc(communicationId).stream()
                    .map(CommunicationService::toAttachmentMetadata)
                    .toList();
            return new BancoCommunicationDetailView(c.getId(), c.getTitle(), c.getContent(), c.getAudienceLabel(),
                    c.getCategory(), c.getCreatedAt(), files, stats(receipts),
                    receipts.stream().filter(r -> !r.confirmed()).toList(), receipts, c.isRichText());
        });
    }

    /**
     * Stato di lettura di ogni comunicazione inviata, per la colonna «Conferme di lettura» dell'elenco del Banco.
     *
     * @param communicationIds comunicazioni dell'elenco
     * @return conteggi per comunicazione; le comunicazioni senza righe destinatario non compaiono
     */
    @Transactional(readOnly = true)
    public Map<UUID, ReadingStats> readingStats(List<UUID> communicationIds) {
        if (communicationIds == null || communicationIds.isEmpty()) {
            return Map.of();
        }
        return recipientRepository.findByCommunicationIdIn(communicationIds).stream()
                .collect(Collectors.groupingBy(CommunicationRecipient::getCommunicationId,
                        Collectors.collectingAndThen(Collectors.toList(), rows -> new ReadingStats(rows.size(),
                                (int) rows.stream().filter(CommunicationRecipient::isOpened).count(),
                                (int) rows.stream().filter(CommunicationRecipient::isConfirmed).count()))));
    }

    private static ReadingStats stats(List<ReadReceiptView> receipts) {
        return new ReadingStats(receipts.size(),
                (int) receipts.stream().filter(r -> r.openedAt() != null).count(),
                (int) receipts.stream().filter(ReadReceiptView::confirmed).count());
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
        List<UUID> commIds = communications.stream().map(Communication::getId).toList();
        Map<UUID, List<AttachmentMetadata>> grouped = attachmentRepository
                .findByCommunicationIdInOrderByUploadedAtAscIdAsc(commIds).stream()
                .map(CommunicationService::toAttachmentMetadata)
                .collect(Collectors.groupingBy(AttachmentMetadata::communicationId));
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
