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
        assertThatCode(() -> new UserAccount("operatore-opt", "opt@example.org", "{bcrypt}hash", Role.OPERATORE_OPT, ORGANIZATION, false))
            .doesNotThrowAnyException();
    }

    @Test
    void usernameWithAtSignIsRejected() {
        assertThatThrownBy(() -> new UserAccount("mario@example.org", "mario@example.org", "{bcrypt}hash", Role.OPERATORE_BANCO, null, false))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void operatoreOptWithoutOrganizationIsRejected() {
        assertThatThrownBy(() -> new UserAccount("operatore-opt", "opt@example.org", "{bcrypt}hash", Role.OPERATORE_OPT, null, false))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void operatoreBancoWithOrganizationIsRejected() {
        assertThatThrownBy(() -> new UserAccount("operatore-banco", "banco@example.org", "{bcrypt}hash", Role.OPERATORE_BANCO, ORGANIZATION, false))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void usernameAndEmailAreStoredInLowerCase() {
        UserAccount account = new UserAccount("Operatore-Banco", "Operatore-Banco@PICUS.example", "{bcrypt}hash", Role.OPERATORE_BANCO, null, false);

        assertThat(account.getUsername()).isEqualTo("operatore-banco");
        assertThat(account.getEmail()).isEqualTo("operatore-banco@picus.example");
    }

    @Test
    void constructorKeepsPasswordChangeRequired() {
        UserAccount account = new UserAccount("operatore-banco", "banco@example.org", "{bcrypt}hash", Role.OPERATORE_BANCO, null, true);

        assertThat(account.isPasswordChangeRequired()).isTrue();
    }

    @Test
    void changePasswordReplacesHashAndClearsFlag() {
        UserAccount account = new UserAccount("operatore-banco", "banco@example.org", "{bcrypt}vecchio", Role.OPERATORE_BANCO, null, true);

        account.changePassword("{bcrypt}nuovo");

        assertThat(account.getPasswordHash()).isEqualTo("{bcrypt}nuovo");
        assertThat(account.isPasswordChangeRequired()).isFalse();
    }

    @Test
    void revokedAccountCannotChangePassword() {
        UserAccount account = new UserAccount("operatore-banco", "banco@example.org", "{bcrypt}vecchio", Role.OPERATORE_BANCO, null, true);
        account.revoke("amministratore-account", java.time.Instant.now());

        assertThatThrownBy(() -> account.changePassword("{bcrypt}nuovo"))
            .isInstanceOf(IllegalStateException.class);
        assertThat(account.getPasswordHash()).isEqualTo("{bcrypt}vecchio");
    }

    @Test
    void blankHashIsRejectedOnChangePassword() {
        UserAccount account = new UserAccount("operatore-banco", "banco@example.org", "{bcrypt}vecchio", Role.OPERATORE_BANCO, null, true);

        assertThatThrownBy(() -> account.changePassword(" "))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(account.getPasswordHash()).isEqualTo("{bcrypt}vecchio");
    }
    @Test
void newAccountIsActiveByDefault() {
    UserAccount account = new UserAccount(
        "operatore-banco",
        "banco@example.org",
        "{bcrypt}hash",
        Role.OPERATORE_BANCO,
        null,
        false
    );

    assertThat(account.isActive()).isTrue();
}

@Test
void deactivatedAccountIsNotActive() {
    UserAccount account = new UserAccount(
        "operatore-banco",
        "banco@example.org",
        "{bcrypt}hash",
        Role.OPERATORE_BANCO,
        null,
        false
    );

    account.revoke("amministratore-account", java.time.Instant.now());

    assertThat(account.isActive()).isFalse();
}
}
