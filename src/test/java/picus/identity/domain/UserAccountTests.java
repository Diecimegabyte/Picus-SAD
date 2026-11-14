package picus.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserAccountTests {

    private static final UUID ORGANIZATION = UUID.randomUUID();

    @Test
    void operatoreOptWithOrganizationIsCreated() {
        assertThatCode(() -> new UserAccount("operatore-opt", "opt@example.org", "{bcrypt}hash", Role.OPERATORE_OPT, ORGANIZATION))
            .doesNotThrowAnyException();
    }

    @Test
    void usernameWithAtSignIsRejected() {
        assertThatThrownBy(() -> new UserAccount("mario@example.org", "mario@example.org", "{bcrypt}hash", Role.OPERATORE_BANCO, null))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void operatoreOptWithoutOrganizationIsRejected() {
        assertThatThrownBy(() -> new UserAccount("operatore-opt", "opt@example.org", "{bcrypt}hash", Role.OPERATORE_OPT, null))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void operatoreBancoWithOrganizationIsRejected() {
        assertThatThrownBy(() -> new UserAccount("operatore-banco", "banco@example.org", "{bcrypt}hash", Role.OPERATORE_BANCO, ORGANIZATION))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void usernameAndEmailAreStoredInLowerCase() {
        UserAccount account = new UserAccount("Operatore-Banco", "Operatore-Banco@PICUS.example", "{bcrypt}hash", Role.OPERATORE_BANCO, null);

        assertThat(account.getUsername()).isEqualTo("operatore-banco");
        assertThat(account.getEmail()).isEqualTo("operatore-banco@picus.example");
    }
}
