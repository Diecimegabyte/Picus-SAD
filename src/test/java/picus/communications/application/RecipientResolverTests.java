package picus.communications.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import picus.communications.api.GroupCompositionType;
import picus.communications.api.RecipientGroupSummaryView;
import picus.communications.api.ResolvedRecipientView;
import picus.communications.domain.AudienceType;
import picus.communications.domain.RecipientGroupNotFoundException;
import picus.communications.domain.RecipientGroupType;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.OperatorAccountView;
import picus.identity.api.OperatorType;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationType;
import picus.organizations.api.OrganizationView;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Il punto unico di risoluzione dei destinatari (ADR-010 §2, US-24 AC 3). */
class RecipientResolverTests {

    private final UUID alpha = UUID.randomUUID();
    private final UUID beta = UUID.randomUUID();
    private final UUID operator = UUID.randomUUID();

    private OrganizationQueryService organizations;
    private IdentityQueryService identity;
    private RecipientGroupService groups;
    private RecipientResolver resolver;

    @BeforeEach
    void setUp() {
        organizations = mock(OrganizationQueryService.class);
        identity = mock(IdentityQueryService.class);
        groups = mock(RecipientGroupService.class);
        resolver = new RecipientResolver(organizations, identity, groups);
        when(organizations.findAllOpts()).thenReturn(List.of(
                new OrganizationView(beta, "OPT Beta", "Pozzuoli", OrganizationType.OPT, "063060", "Comune"),
                new OrganizationView(alpha, "OPT Alpha", "Napoli", OrganizationType.OPT, "063049", "Parrocchia")));
        when(identity.findActiveOperators()).thenReturn(List.of(
                new OperatorAccountView(operator, "op", "Luca Esposito", "Interno", true, OperatorType.INTERNO)));
    }

    @Test
    void allOptsWithoutExclusionsStaysAllOpts() {
        var result = resolver.resolve(AudienceType.TUTTE_LE_OPT, null, Set.of(), Set.of());

        assertThat(result.storedType()).isEqualTo(RecipientGroupType.ALL_OPTS);
        assertThat(result.count()).isEqualTo(2);
        assertThat(result.label()).isEqualTo("Tutte le OPT");
    }

    @Test
    void exclusionsApplyToAllOptsToo() {
        var result = resolver.resolve(AudienceType.TUTTE_LE_OPT, null, Set.of(beta), Set.of());

        assertThat(result.storedType()).isEqualTo(RecipientGroupType.SPECIFIC_OPTS);
        assertThat(result.organizationIds()).containsExactly(alpha);
        assertThat(result.label()).isEqualTo("Tutte le OPT, tranne 1");
    }

    @Test
    void allOperatorsWithAndWithoutExclusions() {
        assertThat(resolver.resolve(AudienceType.TUTTI_GLI_OPERATORI, null, null, Set.of()).storedType())
                .isEqualTo(RecipientGroupType.ALL_OPERATORS);
        assertThatThrownBy(() -> resolver.resolve(AudienceType.TUTTI_GLI_OPERATORI, null, Set.of(operator), Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("escluso tutti");
    }

    @Test
    void chosenOperatorsReceiveItAndInactiveOnesAreIgnored() {
        var result = resolver.resolve(AudienceType.OPERATORI_SCELTI, null, Set.of(), Set.of(operator, UUID.randomUUID()));
        assertThat(result.storedType()).isEqualTo(RecipientGroupType.SPECIFIC_OPERATORS);
        assertThat(result.operatorIds()).containsExactly(operator);
        assertThat(result.label()).isEqualTo("1 operatore scelto");

        assertThatThrownBy(() -> resolver.resolve(AudienceType.OPERATORI_SCELTI, null, Set.of(), Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("almeno un operatore");
        assertThatThrownBy(() -> resolver.resolve(AudienceType.OPERATORI_SCELTI, null, Set.of(), Set.of(UUID.randomUUID())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non sono più attivi");
    }

    @Test
    void chosenOptsReceiveItAndUnknownOnesAreIgnored() {
        var result = resolver.resolve(AudienceType.OPT_SCELTE, null, Set.of(), Set.of(beta, UUID.randomUUID()));
        assertThat(result.storedType()).isEqualTo(RecipientGroupType.SPECIFIC_OPTS);
        assertThat(result.organizationIds()).containsExactly(beta);
        assertThat(result.operatorIds()).isEmpty();
        assertThat(result.label()).isEqualTo("1 OPT scelta");

        assertThatThrownBy(() -> resolver.resolve(AudienceType.OPT_SCELTE, null, Set.of(), Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("almeno un'OPT");
        assertThatThrownBy(() -> resolver.resolve(AudienceType.OPT_SCELTE, null, Set.of(), Set.of(UUID.randomUUID())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non sono più nell'elenco");
    }

    @Test
    void groupOfOptsIsResolvedAtSendingWithExclusions() {
        UUID groupId = UUID.randomUUID();
        when(groups.resolveRecipients(groupId, Set.of())).thenReturn(List.of(
                new ResolvedRecipientView(alpha, "OPT Alpha", picus.communications.api.RecipientGroupType.OPT, "Napoli"),
                new ResolvedRecipientView(beta, "OPT Beta", picus.communications.api.RecipientGroupType.OPT, "Pozzuoli")));
        when(groups.findGroupSummaryById(groupId)).thenReturn(Optional.of(new RecipientGroupSummaryView(
                groupId, "Parrocchie", null, picus.communications.api.RecipientGroupType.OPT, GroupCompositionType.TIPOLOGIA, "Parrocchia", 2)));

        var result = resolver.resolve(AudienceType.GRUPPO, groupId, Set.of(beta, UUID.randomUUID()), Set.of());

        assertThat(result.storedType()).isEqualTo(RecipientGroupType.SPECIFIC_OPTS);
        assertThat(result.organizationIds()).containsExactly(alpha);
        assertThat(result.operatorIds()).isEmpty();
        assertThat(result.count()).isEqualTo(1);
        // L'identificativo estraneo non conta come escluso.
        assertThat(result.label()).isEqualTo("Gruppo «Parrocchie», tranne 1");
    }

    @Test
    void groupOfOperatorsReachesTheOperators() {
        UUID groupId = UUID.randomUUID();
        when(groups.resolveRecipients(groupId, Set.of())).thenReturn(List.of(
                new ResolvedRecipientView(operator, "Luca Esposito", picus.communications.api.RecipientGroupType.OPERATORE, "Interno")));
        when(groups.findGroupSummaryById(groupId)).thenReturn(Optional.of(new RecipientGroupSummaryView(
                groupId, "Operatori interni", null, picus.communications.api.RecipientGroupType.OPERATORE, GroupCompositionType.TIPOLOGIA, "Interno", 1)));

        var result = resolver.resolve(AudienceType.GRUPPO, groupId, Set.of(), Set.of());

        assertThat(result.storedType()).isEqualTo(RecipientGroupType.SPECIFIC_OPERATORS);
        assertThat(result.operatorIds()).containsExactly(operator);
        assertThat(result.label()).isEqualTo("Gruppo «Operatori interni»");
    }

    @Test
    void groupIsRequiredAndMustExist() {
        assertThatThrownBy(() -> resolver.resolve(AudienceType.GRUPPO, null, Set.of(), Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Scegli il gruppo");

        UUID missing = UUID.randomUUID();
        when(groups.resolveRecipients(missing, Set.of())).thenThrow(new RecipientGroupNotFoundException(missing));
        assertThatThrownBy(() -> resolver.resolve(AudienceType.GRUPPO, missing, Set.of(), Set.of()))
                .isInstanceOf(RecipientGroupNotFoundException.class);
    }

    @Test
    void emptyGroupCannotBeUsed() {
        UUID groupId = UUID.randomUUID();
        when(groups.resolveRecipients(groupId, Set.of())).thenReturn(List.of());

        assertThatThrownBy(() -> resolver.resolve(AudienceType.GRUPPO, groupId, Set.of(), Set.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non ha destinatari");
    }

    @Test
    void candidatesAreSortedByName() {
        assertThat(resolver.candidates(AudienceType.TUTTE_LE_OPT, null))
                .extracting(ResolvedRecipientView::displayName)
                .containsExactly("OPT Alpha", "OPT Beta");
    }
}
