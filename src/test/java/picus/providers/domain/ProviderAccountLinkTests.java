package picus.providers.domain;

import static org.assertj.core.api.Assertions.*;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProviderAccountLinkTests {

    @Test void optErogatriceAnswersThroughItsOrganization() {
        UUID org = UUID.randomUUID();
        var provider = new Provider(UUID.randomUUID(), "OPT Beta", ProviderKind.OPT_EROGATRICE, "Comune demo",
            Set.of(), org, null);
        assertThat(provider.getOrganizationId()).isEqualTo(org);
        assertThat(provider.getAccountUserId()).isNull();
    }

    @Test void accountLinkMustMatchTheProviderKind() {
        assertThatThrownBy(() -> new Provider(UUID.randomUUID(), "Centro", ProviderKind.CENTRO_PICUS, "Comune",
            Set.of(), UUID.randomUUID(), null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Provider(UUID.randomUUID(), "OPT", ProviderKind.OPT_EROGATRICE, "Comune",
            Set.of(), null, UUID.randomUUID())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Provider(UUID.randomUUID(), "Operatore", ProviderKind.OPERATORE_PAGATO_DAL_BANCO,
            "Comune", Set.of(), UUID.randomUUID(), null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test void operatorProvidedByAnOptAnswersThroughItsOrganization() {
        UUID org = UUID.randomUUID();
        var provider = new Provider(UUID.randomUUID(), "Operatore OPT", ProviderKind.OPERATORE_OPT, "Comune demo",
            Set.of(), org, null);
        assertThat(provider.getOrganizationId()).isEqualTo(org);
        assertThat(provider.getAccountUserId()).isNull();
    }

    @Test void operatorProvidedByAnOptNeedsItsOrganization() {
        assertThatThrownBy(() -> new Provider(UUID.randomUUID(), "Operatore OPT", ProviderKind.OPERATORE_OPT,
            "Comune demo", Set.of(), null, null)).isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Un operatore messo a disposizione da un'OPT richiede l'OPT di appartenenza.");
    }

    @Test void operatorProvidedByAnOptHasNoAccountUser() {
        assertThatThrownBy(() -> new Provider(UUID.randomUUID(), "Operatore OPT", ProviderKind.OPERATORE_OPT,
            "Comune demo", Set.of(), UUID.randomUUID(), UUID.randomUUID())).isInstanceOf(IllegalArgumentException.class);
    }
}
