package picus.communications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import picus.communications.api.GroupCompositionType;
import picus.communications.api.RecipientGroupType;
import picus.communications.application.CreateRecipientGroupCommand;
import picus.communications.application.RecipientGroupService;
import picus.communications.application.UpdateRecipientGroupCommand;
import picus.communications.domain.CompositionMethod;
import picus.communications.domain.DuplicateRecipientGroupNameException;
import picus.communications.domain.RecipientGroup;
import picus.communications.domain.RecipientGroupNotFoundException;
import picus.communications.domain.RecipientGroupRepository;
import picus.communications.domain.RecipientGroupTarget;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.OperatorAccountView;
import picus.identity.api.OperatorType;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;

@ExtendWith(MockitoExtension.class)
class RecipientGroupServiceTests {

    @Mock RecipientGroupRepository repository;
    @Mock OrganizationQueryService organizationQueries;
    @Mock IdentityQueryService identityQueries;

    RecipientGroupService service;

    @BeforeEach
    void setUp() {
        service = new RecipientGroupService(repository, organizationQueries, identityQueries);
    }

    @Test
    void createGroupSavesGroupAndReturnsId() {
        CreateRecipientGroupCommand command = new CreateRecipientGroupCommand(
                "Gruppo Test", "Descrizione", RecipientGroupType.OPT,
                GroupCompositionType.TIPOLOGIA, "Parrocchia", null);

        when(repository.existsByNameIgnoreCase("Gruppo Test")).thenReturn(false);
        when(repository.save(any(RecipientGroup.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UUID id = service.createGroup(command, "admin");

        assertThat(id).isNotNull();
        verify(repository).save(any(RecipientGroup.class));
    }

    @Test
    void createGroupThrowsIfNameExists() {
        CreateRecipientGroupCommand command = new CreateRecipientGroupCommand(
                "Esistente", "Descrizione", RecipientGroupType.OPT,
                GroupCompositionType.TIPOLOGIA, "Parrocchia", null);

        when(repository.existsByNameIgnoreCase("Esistente")).thenReturn(true);

        assertThatThrownBy(() -> service.createGroup(command, "admin"))
                .isInstanceOf(DuplicateRecipientGroupNameException.class)
                .hasMessageContaining("Esiste già un gruppo");
    }

    @Test
    void updateGroupModifiesExistingGroup() {
        UUID id = UUID.randomUUID();
        RecipientGroup group = new RecipientGroup("Vecchio", "Desc", RecipientGroupTarget.OPT,
                CompositionMethod.TIPOLOGIA, "Comune", null, "admin", null);

        when(repository.findById(id)).thenReturn(Optional.of(group));
        when(repository.existsByNameIgnoreCaseAndIdNot("Nuovo", id)).thenReturn(false);
        UUID opt = UUID.randomUUID();
        UUID unknown = UUID.randomUUID();
        when(organizationQueries.findAllOpts()).thenReturn(List.of(
                new OrganizationView(opt, "OPT A", "Comune A", picus.organizations.api.OrganizationType.OPT, null, "Parrocchia")));

        UpdateRecipientGroupCommand command = new UpdateRecipientGroupCommand(
                "Nuovo", "Nuova Desc", RecipientGroupType.OPT,
                GroupCompositionType.MANUALE, null, Set.of(opt, unknown));

        service.updateGroup(id, command, "editor");

        assertThat(group.getName()).isEqualTo("Nuovo");
        assertThat(group.getCompositionType()).isEqualTo(CompositionMethod.MANUALE);
        assertThat(group.getMemberIds()).containsExactly(opt);
        assertThat(group.getUpdatedBy()).isEqualTo("editor");
        verify(repository).save(group);
    }

    @Test
    void updateGroupThrowsIfNameTakenByAnotherGroup() {
        UUID id = UUID.randomUUID();
        RecipientGroup group = new RecipientGroup("Vecchio", "Desc", RecipientGroupTarget.OPT,
                CompositionMethod.TIPOLOGIA, "Comune", null, "admin", null);
        when(repository.findById(id)).thenReturn(Optional.of(group));
        when(repository.existsByNameIgnoreCaseAndIdNot("Altro", id)).thenReturn(true);

        assertThatThrownBy(() -> service.updateGroup(id, new UpdateRecipientGroupCommand(
                "Altro", null, RecipientGroupType.OPT, GroupCompositionType.TIPOLOGIA, "Comune", null), "editor"))
                .isInstanceOf(DuplicateRecipientGroupNameException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void manualGroupRejectsMembersOfAnotherTargetType() {
        UUID opt = UUID.randomUUID();
        when(repository.existsByNameIgnoreCase("Operatori")).thenReturn(false);
        when(identityQueries.findActiveOperators()).thenReturn(List.of(
                new OperatorAccountView(UUID.randomUUID(), "op1", "Operatore 1", "Interno", true, OperatorType.INTERNO)));

        // Un'OPT non può entrare in un gruppo di operatori.
        assertThatThrownBy(() -> service.createGroup(new CreateRecipientGroupCommand(
                "Operatori", null, RecipientGroupType.OPERATORE, GroupCompositionType.MANUALE, null, Set.of(opt)), "banco"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("destinatario valido");
        verify(repository, never()).save(any());
    }

    @Test
    void typologyCountsIgnoreCaseAndSpaces() {
        when(organizationQueries.findAllOpts()).thenReturn(List.of(
                new OrganizationView(UUID.randomUUID(), "A", "X", picus.organizations.api.OrganizationType.OPT, null, "Parrocchia"),
                new OrganizationView(UUID.randomUUID(), "B", "X", picus.organizations.api.OrganizationType.OPT, null, " parrocchia "),
                new OrganizationView(UUID.randomUUID(), "C", "X", picus.organizations.api.OrganizationType.OPT, null, null)));
        when(identityQueries.findActiveOperators()).thenReturn(List.of());

        var counts = service.getTypologyCountsByTarget();

        assertThat(counts.get(RecipientGroupType.OPT)).containsEntry("Parrocchia", 2L).containsEntry("Comune", 0L);
        assertThat(counts.get(RecipientGroupType.OPERATORE)).containsEntry("Interno", 0L);
    }

    @Test
    void choicesAreAvailableForEveryTargetType() {
        UUID opt = UUID.randomUUID();
        UUID op = UUID.randomUUID();
        when(organizationQueries.findAllOpts()).thenReturn(List.of(
                new OrganizationView(opt, "OPT A", "Comune A", picus.organizations.api.OrganizationType.OPT, null, "Banco alimentare")));
        when(identityQueries.findActiveOperators()).thenReturn(List.of(
                new OperatorAccountView(op, "op1", "Operatore 1", "Interno", true, OperatorType.INTERNO)));

        var typologies = service.getAvailableTypologiesByTarget();
        var recipients = service.getAvailableRecipientsByTarget();

        assertThat(typologies.get(RecipientGroupType.OPT)).contains("Parrocchia", "Comune", "Protezione Civile", "Banco alimentare");
        assertThat(typologies.get(RecipientGroupType.OPERATORE)).contains("Interno", "Esterno sul territorio");
        assertThat(recipients.get(RecipientGroupType.OPT)).extracting(c -> c.id()).containsExactly(opt);
        assertThat(recipients.get(RecipientGroupType.OPERATORE)).extracting(c -> c.id()).containsExactly(op);
    }

    @Test
    void deleteGroupRemovesGroup() {
        UUID id = UUID.randomUUID();
        RecipientGroup group = mock(RecipientGroup.class);
        when(repository.findById(id)).thenReturn(Optional.of(group));

        service.deleteGroup(id);

        verify(repository).delete(group);
    }

    @Test
    void deleteGroupThrowsIfNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteGroup(id))
                .isInstanceOf(RecipientGroupNotFoundException.class);
    }

    @Test
    void resolveRecipientsByTypologyForOpt() {
        UUID groupId = UUID.randomUUID();
        RecipientGroup group = new RecipientGroup("Gruppo Parrocchie", "", RecipientGroupTarget.OPT,
                CompositionMethod.TIPOLOGIA, "Parrocchia", null, "admin", null);

        when(repository.findById(groupId)).thenReturn(Optional.of(group));

        UUID opt1 = UUID.randomUUID();
        UUID opt2 = UUID.randomUUID();
        when(organizationQueries.findAllOpts()).thenReturn(List.of(
                new OrganizationView(opt1, "Parrocchia A", "Comune A", picus.organizations.api.OrganizationType.OPT, null, "Parrocchia"),
                new OrganizationView(opt2, "Comune B", "Comune B", picus.organizations.api.OrganizationType.OPT, null, "Comune")
        ));

        var resolved = service.resolveRecipients(groupId, Collections.emptySet());

        assertThat(resolved).hasSize(1);
        assertThat(resolved.get(0).recipientId()).isEqualTo(opt1);
    }

    @Test
    void resolveRecipientsManualWithExclusions() {
        UUID groupId = UUID.randomUUID();
        UUID mem1 = UUID.randomUUID();
        UUID mem2 = UUID.randomUUID();
        RecipientGroup group = new RecipientGroup("Manuale", "", RecipientGroupTarget.OPERATORE,
                CompositionMethod.MANUALE, null, Set.of(mem1, mem2), "admin", null);

        when(repository.findById(groupId)).thenReturn(Optional.of(group));

        when(identityQueries.findActiveOperators()).thenReturn(List.of(
                new OperatorAccountView(mem1, "op1", "Operatore 1", "Interno", true, OperatorType.INTERNO),
                new OperatorAccountView(mem2, "op2", "Operatore 2", "Esterno", true, OperatorType.ESTERNO)
        ));

        // Escludiamo mem2
        var resolved = service.resolveRecipients(groupId, Set.of(mem2));

        assertThat(resolved).hasSize(1);
        assertThat(resolved.get(0).recipientId()).isEqualTo(mem1);
    }

    @Test
    void domainValidationsOnRecipientGroup() {
        assertThatThrownBy(() -> new RecipientGroup("", "Desc", RecipientGroupTarget.OPT,
                CompositionMethod.TIPOLOGIA, "Tip", null, "user", null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new RecipientGroup("Nome", "Desc", RecipientGroupTarget.OPT,
                CompositionMethod.TIPOLOGIA, null, null, "user", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("filtro è obbligatoria");
    }
}
