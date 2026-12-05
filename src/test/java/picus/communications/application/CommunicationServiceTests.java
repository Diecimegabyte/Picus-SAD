package picus.communications.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import picus.communications.api.ResolvedRecipientView;
import picus.communications.domain.AudienceType;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.CommunicationAttachmentRepository;
import picus.communications.domain.CommunicationRepository;
import picus.communications.domain.RecipientGroupType;
import picus.communications.domain.RecipientKind;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import picus.identity.api.IdentityQueryService;

class CommunicationServiceTests {

    private CommunicationRepository repository;
    private RecipientResolver resolver;
    private RecipientGroupService recipientGroupService;
    private CommunicationRecipientRepository recipients;
    private Clock clock;
    private CommunicationService service;

    @BeforeEach
    void setUp() {
        repository = mock(CommunicationRepository.class);
        resolver = mock(RecipientResolver.class);
        recipientGroupService = mock(RecipientGroupService.class);
        recipients = mock(CommunicationRecipientRepository.class);
        clock = Clock.fixed(Instant.parse("2026-11-21T10:00:00Z"), ZoneId.of("UTC"));
        service = new CommunicationService(repository, resolver, recipientGroupService,
                mock(CommunicationAttachmentRepository.class), mock(IdentityQueryService.class), recipients,
                mock(CommunicationAccessPolicy.class), clock,
                mock(org.springframework.context.ApplicationEventPublisher.class));
    }

    @Test
    void sendingSavesOneRecipientRowPerResolvedRecipient() {
        UUID alpha = UUID.randomUUID();
        UUID operator = UUID.randomUUID();
        when(resolver.resolve(any(), any(), any(), any())).thenReturn(new RecipientResolver.ResolvedAudience(
                RecipientGroupType.ALL_OPTS, Set.of(), Set.of(), "Tutte le OPT", 2, List.of(
                    new ResolvedRecipientView(alpha, "OPT Alpha", picus.communications.api.RecipientGroupType.OPT, "Napoli"),
                    new ResolvedRecipientView(operator, "Luca Esposito", picus.communications.api.RecipientGroupType.OPERATORE, "Interno"))));

        UUID id = service.createCommunication(new CreateCommunicationCommand(
                "Avviso", "Testo", AudienceType.TUTTE_LE_OPT, null, Set.of(), CommunicationCategory.INSTITUTIONAL, UUID.randomUUID()));

        ArgumentCaptor<CommunicationRecipient> rows = ArgumentCaptor.forClass(CommunicationRecipient.class);
        verify(recipients, times(2)).save(rows.capture());
        assertThat(rows.getAllValues()).allSatisfy(r -> {
            assertThat(r.getCommunicationId()).isEqualTo(id);
            assertThat(r.isOpened()).isFalse();
        });
        assertThat(rows.getAllValues()).extracting(CommunicationRecipient::getRecipientKind, CommunicationRecipient::getRecipientId,
                CommunicationRecipient::getDisplayName)
            .containsExactly(tuple(RecipientKind.OPT, alpha, "OPT Alpha"), tuple(RecipientKind.OPERATORE, operator, "Luca Esposito"));
    }

    @Test
    void anIdAlreadySavedIsNotSentAgain() {
        UUID sendId = UUID.randomUUID();
        UUID author = UUID.randomUUID();
        CreateCommunicationCommand first = send(sendId, author, "Testo", AudienceType.TUTTE_LE_OPT, pdf("v1"));
        when(repository.findById(sendId)).thenReturn(java.util.Optional.of(savedFrom(first)));

        UUID id = service.createCommunication(send(sendId, author, "Testo", AudienceType.TUTTE_LE_OPT, pdf("v1")));

        assertThat(id).isEqualTo(sendId);
        verify(repository, never()).save(any());
        verifyNoInteractions(resolver, recipients);
    }

    @Test
    void anIdAlreadySavedWithDifferentTextIsAConflict() {
        assertConflict(send(null, null, "Testo corretto", AudienceType.TUTTE_LE_OPT, pdf("v1")));
    }

    @Test
    void anIdAlreadySavedWithDifferentRecipientsIsAConflict() {
        assertConflict(send(null, null, "Testo", AudienceType.TUTTI_GLI_OPERATORI, pdf("v1")));
    }

    @Test
    void anIdAlreadySavedWithADifferentAttachmentIsAConflict() {
        assertConflict(send(null, null, "Testo", AudienceType.TUTTE_LE_OPT, pdf("v2")));
    }

    /** Il primo invio ha testo «Testo», tutte le OPT e il PDF «v1»; {@code retry} ripete l'id con un dato cambiato. */
    private void assertConflict(CreateCommunicationCommand retry) {
        UUID sendId = UUID.randomUUID();
        UUID author = UUID.randomUUID();
        CreateCommunicationCommand first = send(sendId, author, "Testo", AudienceType.TUTTE_LE_OPT, pdf("v1"));
        when(repository.findById(sendId)).thenReturn(java.util.Optional.of(savedFrom(first)));
        CreateCommunicationCommand sameId = new CreateCommunicationCommand(retry.title(), retry.content(), retry.audience(),
                retry.groupId(), retry.excludedIds(), retry.category(), author, retry.attachments(), sendId);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.createCommunication(sameId))
            .isInstanceOf(CommunicationIdConflictException.class);
        verify(repository, never()).save(any());
        verifyNoInteractions(resolver, recipients);
    }

    private static CreateCommunicationCommand send(UUID sendId, UUID author, String content, AudienceType audience,
            AttachmentUpload attachment) {
        return new CreateCommunicationCommand("Avviso", content, audience, null, Set.of(),
                CommunicationCategory.INSTITUTIONAL, author, List.of(attachment), sendId);
    }

    private static AttachmentUpload pdf(String body) {
        byte[] bytes = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return new AttachmentUpload("circolare.pdf", "application/pdf", bytes.length, bytes);
    }

    private static Communication savedFrom(CreateCommunicationCommand command) {
        return new Communication(command.communicationId(), command.title(), command.content(), RecipientGroupType.ALL_OPTS,
                Set.of(), Set.of(), null, command.category(), command.authorAccountId(), java.time.Instant.now(),
                CommunicationService.fingerprintOf(command));
    }

    @Test
    void createsAndSavesQuarterlyReportReminderForAGroupOfOpts() {
        UUID authorId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        UUID targetOrgId = UUID.randomUUID();
        UUID excluded = UUID.randomUUID();
        when(resolver.resolve(AudienceType.GRUPPO, groupId, Set.of(excluded), Set.of())).thenReturn(new RecipientResolver.ResolvedAudience(
                RecipientGroupType.SPECIFIC_OPTS, Set.of(targetOrgId), Set.of(), "Gruppo «Parrocchie», tranne 1", 1));

        UUID generatedId = service.createCommunication(new CreateCommunicationCommand(
                "Sollecito Scheda Trimestrale Q4",
                "Si ricorda di inviare la scheda entro il 30 del mese.",
                AudienceType.GRUPPO, groupId, Set.of(excluded),
                CommunicationCategory.QUARTERLY_REPORT_REMINDER, authorId));

        assertThat(generatedId).isNotNull();
        ArgumentCaptor<Communication> captor = ArgumentCaptor.forClass(Communication.class);
        verify(repository).save(captor.capture());
        Communication saved = captor.getValue();
        assertThat(saved.getTitle()).isEqualTo("Sollecito Scheda Trimestrale Q4");
        assertThat(saved.getCategory()).isEqualTo(CommunicationCategory.QUARTERLY_REPORT_REMINDER);
        assertThat(saved.getRecipientGroup()).isEqualTo(RecipientGroupType.SPECIFIC_OPTS);
        assertThat(saved.getTargetOrganizationIds()).containsExactly(targetOrgId);
        assertThat(saved.getAudienceLabel()).isEqualTo("Gruppo «Parrocchie», tranne 1");
        assertThat(saved.getCreatedAt()).isEqualTo(Instant.parse("2026-11-21T10:00:00Z"));
        assertThat(saved.isRecipient(targetOrgId)).isTrue();
        assertThat(saved.isRecipient(excluded)).isFalse();
    }

    @Test
    void createsCommunicationForAGroupOfOperators() {
        UUID operator = UUID.randomUUID();
        when(resolver.resolve(any(), any(), any(), any())).thenReturn(new RecipientResolver.ResolvedAudience(
                RecipientGroupType.SPECIFIC_OPERATORS, Set.of(), Set.of(operator), "Gruppo «Operatori interni»", 1));

        service.createCommunication(new CreateCommunicationCommand(
                "Turni di dicembre", "Testo", AudienceType.GRUPPO, UUID.randomUUID(), Set.of(),
                CommunicationCategory.INSTITUTIONAL, UUID.randomUUID()));

        ArgumentCaptor<Communication> captor = ArgumentCaptor.forClass(Communication.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getTargetOperatorIds()).containsExactly(operator);
        assertThat(captor.getValue().isOperatorRecipient(operator)).isTrue();
        assertThat(captor.getValue().isOperatorRecipient(UUID.randomUUID())).isFalse();
    }

    @Test
    void nothingIsSavedWhenNoRecipientIsLeft() {
        when(resolver.resolve(any(), any(), any(), any())).thenThrow(new IllegalArgumentException("Hai escluso tutti i destinatari"));

        assertThatThrownBy(() -> service.createCommunication(new CreateCommunicationCommand(
                "Titolo", "Testo", AudienceType.TUTTE_LE_OPT, null, Set.of(UUID.randomUUID()),
                CommunicationCategory.INSTITUTIONAL, UUID.randomUUID())))
            .isInstanceOf(IllegalArgumentException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void listsCommunicationsForSpecificOrganization() {
        UUID orgId = UUID.randomUUID();
        Communication c1 = new Communication(
                UUID.randomUUID(), "Titolo 1", "Testo 1",
                RecipientGroupType.SPECIFIC_OPTS, Set.of(orgId),
                CommunicationCategory.QUARTERLY_REPORT_REMINDER, UUID.randomUUID(), Instant.now(clock)
        );
        when(recipients.findByRecipientKindAndRecipientId(RecipientKind.OPT, orgId))
            .thenReturn(List.of(new CommunicationRecipient(c1.getId(), RecipientKind.OPT, orgId, "OPT")));
        when(repository.findAllByIds(List.of(c1.getId()))).thenReturn(List.of(c1));

        List<CommunicationSummaryView> result = service.listForOrganization(orgId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).title()).isEqualTo("Titolo 1");
        assertThat(result.get(0).category()).isEqualTo(CommunicationCategory.QUARTERLY_REPORT_REMINDER);
        assertThat(result.get(0).audienceLabel()).isEqualTo("OPT selezionate");
    }

    @Test
    void listsCommunicationsForAnOperator() {
        UUID operator = UUID.randomUUID();
        Communication turni = new Communication(
                UUID.randomUUID(), "Turni", "Testo", RecipientGroupType.SPECIFIC_OPERATORS, Set.of(), Set.of(operator),
                "Gruppo «Operatori interni»", CommunicationCategory.INSTITUTIONAL, UUID.randomUUID(), Instant.now(clock));
        when(recipients.findByRecipientKindAndRecipientId(RecipientKind.OPERATORE, operator))
            .thenReturn(List.of(new CommunicationRecipient(turni.getId(), RecipientKind.OPERATORE, operator, "Luca Esposito")));
        when(repository.findAllByIds(List.of(turni.getId()))).thenReturn(List.of(turni));

        assertThat(service.listForOperator(operator)).extracting(CommunicationSummaryView::audienceLabel)
            .containsExactly("Gruppo «Operatori interni»");
    }

    @Test
    void withoutARecipientRowNothingIsListed() {
        // Prima dello snapshot «tutte le OPT» si calcolava alla lettura: qualsiasi organizzazione la vedeva.
        assertThat(service.listForOrganization(UUID.randomUUID())).isEmpty();
        verify(repository, never()).findByRecipientGroupIn(any());
    }
}
