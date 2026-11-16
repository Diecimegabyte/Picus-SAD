package picus.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Profilo dell'Operatore pagato dal Banco: tipologia, nome e contatti (US-01, criterio 1). */
class OperatorProfileTests {

    @Test
    void profileStoresTrimmedData() {
        UUID accountId = UUID.randomUUID();

        OperatorProfile profile = new OperatorProfile(accountId, OperatorType.ESTERNO, " Anna Bianchi ", " 081 000 ");

        assertThat(profile.getAccountId()).isEqualTo(accountId);
        assertThat(profile.getType()).isEqualTo(OperatorType.ESTERNO);
        assertThat(profile.getFullName()).isEqualTo("Anna Bianchi");
        assertThat(profile.getPhone()).isEqualTo("081 000");
    }

    @Test
    void missingDataAreRejected() {
        UUID accountId = UUID.randomUUID();

        assertThatThrownBy(() -> new OperatorProfile(accountId, null, "Anna Bianchi", "081"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OperatorProfile(accountId, OperatorType.INTERNO, " ", "081"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OperatorProfile(accountId, OperatorType.INTERNO, "Anna Bianchi", null))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void invalidUpdateLeavesTheProfileUnchanged() {
        OperatorProfile profile = new OperatorProfile(UUID.randomUUID(), OperatorType.INTERNO, "Anna Bianchi", "081");

        assertThatThrownBy(() -> profile.update(OperatorType.ESTERNO, "Anna Rossi", " "))
            .isInstanceOf(IllegalArgumentException.class);

        assertThat(profile.getType()).isEqualTo(OperatorType.INTERNO);
        assertThat(profile.getFullName()).isEqualTo("Anna Bianchi");
    }
}
