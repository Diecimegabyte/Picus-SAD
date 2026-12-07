package picus.communications.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import picus.communications.domain.AudienceType;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationAttachment;
import picus.communications.domain.CommunicationAttachmentRepository;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.CommunicationRepository;
import picus.communications.domain.RecipientKind;
import picus.communications.domain.InvalidAttachmentException;
import picus.communications.domain.RecipientGroupType;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;

class CommunicationAttachmentServiceTests {

    private static final UUID BANCO_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");
    private static final UUID OPT_USER_ID = UUID.fromString("bbbbbbbb-0000-0000-0000-000000000002");
    private static final UUID OPT_ALPHA_ORG = UUID.fromString("cccccccc-0000-0000-0000-000000000003");
    private static final UUID OPT_BETA_ORG = UUID.fromString("cccccccc-0000-0000-0000-000000000004");
    private static final UUID OPERATOR_ID = UUID.fromString("dddddddd-0000-0000-0000-000000000005");

    private CommunicationRepository communicationRepository;
    private RecipientResolver recipientResolver;
    private RecipientGroupService recipientGroupService;
    private CommunicationAttachmentRepository attachmentRepository;
    private IdentityQueryService identityQueryService;
    private CommunicationRecipientRepository recipientRepository;
    private Clock clock;
    private CommunicationService service;

    @BeforeEach
    void setUp() {
        communicationRepository = mock(CommunicationRepository.class);
        recipientResolver = mock(RecipientResolver.class);
        recipientGroupService = mock(RecipientGroupService.class);
        attachmentRepository = mock(CommunicationAttachmentRepository.class);
        identityQueryService = mock(IdentityQueryService.class);
        recipientRepository = mock(CommunicationRecipientRepository.class);
        clock = Clock.fixed(Instant.parse("2026-11-23T10:00:00Z"), ZoneId.of("UTC"));
        service = new CommunicationService(
                communicationRepository,
                recipientResolver,
                recipientGroupService,
                attachmentRepository,
                identityQueryService,
                recipientRepository,
                new CommunicationAccessPolicy(identityQueryService, recipientRepository),
                clock, mock(org.springframework.context.ApplicationEventPublisher.class));
    }

    @Test
    void createsCommunicationAndSavesMultipleAttachmentsAtomically() {
        when(recipientResolver.resolve(AudienceType.TUTTE_LE_OPT, null, Set.of(), Set.of()))
                .thenReturn(new RecipientResolver.ResolvedAudience(
                        RecipientGroupType.ALL_OPTS, Set.of(), Set.of(), "Tutte le OPT", 2));
        when(attachmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        byte[] pdfBytes = "%PDF-1.7\ncircolare".getBytes(StandardCharsets.UTF_8);
        byte[] xlsxBytes = new byte[] {0x50, 0x4B, 0x03, 0x04, 0x14, 0x00};

        UUID id = service.createCommunication(new CreateCommunicationCommand(
                "Circolare modulistica",
                "In allegato i moduli aggiornati.",
                AudienceType.TUTTE_LE_OPT,
                null,
                Set.of(),
                CommunicationCategory.INSTITUTIONAL,
                BANCO_ID,
                List.of(
                        new AttachmentUpload("circolare.pdf", "application/pdf", pdfBytes.length, pdfBytes),
                        new AttachmentUpload("tabella.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", xlsxBytes.length, xlsxBytes))));

        assertThat(id).isNotNull();
        verify(communicationRepository).save(any(Communication.class));
        verify(attachmentRepository, times(2)).save(any(CommunicationAttachment.class));
    }

    @Test
    void invalidSecondAttachmentPreventsSavingCommunicationAndAnyFile() {
        when(recipientResolver.resolve(AudienceType.TUTTE_LE_OPT, null, Set.of(), Set.of()))
                .thenReturn(new RecipientResolver.ResolvedAudience(
                        RecipientGroupType.ALL_OPTS, Set.of(), Set.of(), "Tutte le OPT", 2));

        byte[] pdfBytes = "%PDF-1.7\nvalido".getBytes(StandardCharsets.UTF_8);
        byte[] badBytes = "eseguibile".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> service.createCommunication(new CreateCommunicationCommand(
                "Titolo",
                "Contenuto",
                AudienceType.TUTTE_LE_OPT,
                null,
                Set.of(),
                CommunicationCategory.INSTITUTIONAL,
                BANCO_ID,
                List.of(
                        new AttachmentUpload("ok.pdf", "application/pdf", pdfBytes.length, pdfBytes),
                        new AttachmentUpload("virus.exe", "application/octet-stream", badBytes.length, badBytes)))))
                .isInstanceOf(InvalidAttachmentException.class);

        verify(communicationRepository, never()).save(any());
        verify(attachmentRepository, never()).save(any());
    }

    @Test
    void downloadAttachmentEnforcesCommunicationScopeAndRoleVisibility() {
        UUID commId = UUID.randomUUID();
        UUID otherCommId = UUID.randomUUID();
        byte[] pdfBytes = "%PDF-1.5\nmodulo".getBytes(StandardCharsets.UTF_8);
        Communication comm = new Communication(
                commId, "Avviso", "Testo", RecipientGroupType.SPECIFIC_OPTS,
                Set.of(OPT_ALPHA_ORG), Set.of(), "OPT selezionate",
                CommunicationCategory.INSTITUTIONAL, BANCO_ID, Instant.now(clock));
        CommunicationAttachment stored = new CommunicationAttachment(
                commId, "modulo.pdf", "application/pdf", pdfBytes, BANCO_ID);

        when(attachmentRepository.findByIdAndCommunicationId(stored.getId(), commId)).thenReturn(Optional.of(stored));
        when(communicationRepository.findById(commId)).thenReturn(Optional.of(comm));
        // Snapshot: solo OPT Alpha ha la riga destinatario di questa comunicazione.
        when(recipientRepository.findByCommunicationIdAndRecipientKindAndRecipientId(commId, RecipientKind.OPT, OPT_ALPHA_ORG))
                .thenReturn(Optional.of(new CommunicationRecipient(commId, RecipientKind.OPT, OPT_ALPHA_ORG, "OPT Alpha")));

        // Banco: autorizzato solo sulla comunicazione corretta
        when(identityQueryService.currentUser())
                .thenReturn(new CurrentUser(BANCO_ID, "banco", UserRole.OPERATORE_BANCO, null));
        assertThat(service.downloadAttachmentForBanco(commId, stored.getId())).isPresent();
        assertThat(service.downloadAttachmentForBanco(otherCommId, stored.getId())).isEmpty();
        assertThat(service.downloadAttachmentForRecipient(commId, stored.getId())).isEmpty();

        // OPT Alpha (destinataria): autorizzata solo sulla comunicazione corretta
        when(identityQueryService.currentUser())
                .thenReturn(new CurrentUser(OPT_USER_ID, "opt-alpha", UserRole.OPERATORE_OPT, OPT_ALPHA_ORG));
        Optional<AttachmentDownload> download = service.downloadAttachmentForRecipient(commId, stored.getId());
        assertThat(download).isPresent();
        assertThat(download.get().content()).isEqualTo(pdfBytes);
        assertThat(service.downloadAttachmentForRecipient(otherCommId, stored.getId())).isEmpty();
        assertThat(service.downloadAttachmentForBanco(commId, stored.getId())).isEmpty();

        // OPT Beta (non destinataria): vuoto (404 uniforme)
        when(identityQueryService.currentUser())
                .thenReturn(new CurrentUser(OPT_USER_ID, "opt-beta", UserRole.OPERATORE_OPT, OPT_BETA_ORG));
        assertThat(service.downloadAttachmentForRecipient(commId, stored.getId())).isEmpty();

        // Operatore non destinatario: vuoto
        when(identityQueryService.currentUser())
                .thenReturn(new CurrentUser(OPERATOR_ID, "op", UserRole.OPERATORE_PAGATO_DAL_BANCO, null));
        assertThat(service.downloadAttachmentForRecipient(commId, stored.getId())).isEmpty();

        // Amministratore Account: vuoto
        when(identityQueryService.currentUser())
                .thenReturn(new CurrentUser(BANCO_ID, "admin", UserRole.AMMINISTRATORE_ACCOUNT, null));
        assertThat(service.downloadAttachmentForRecipient(commId, stored.getId())).isEmpty();
        assertThat(service.downloadAttachmentForBanco(commId, stored.getId())).isEmpty();

        // Parametri nulli o inesistenti: vuoto
        assertThat(service.downloadAttachmentForRecipient(null, stored.getId())).isEmpty();
        assertThat(service.downloadAttachmentForRecipient(commId, null)).isEmpty();
        assertThat(service.downloadAttachmentForBanco(null, stored.getId())).isEmpty();
        assertThat(service.downloadAttachmentForBanco(commId, null)).isEmpty();
    }
}
