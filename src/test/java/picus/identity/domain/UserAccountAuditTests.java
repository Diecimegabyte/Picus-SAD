package picus.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Revoca, modifica e tracciamento di autore e data sugli account (US-01, QS-02). */
class UserAccountAuditTests {

    private static final Instant NOW = Instant.parse("2026-11-16T10:00:00Z");

    private static UserAccount optAccount() {
        return new UserAccount("opt-nuova", "opt@example.org", "{bcrypt}hash", Role.OPERATORE_OPT,
            UUID.randomUUID(), true);
    }

    @Test
    void creationRecordsAuthorAndDate() {
        UserAccount account = optAccount();

        account.recordCreation("amministratore-account", NOW);

        assertThat(account.getCreatedBy()).isEqualTo("amministratore-account");
        assertThat(account.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void revocationDisablesTheAccountAndRecordsAuthorAndDate() {
        UserAccount account = optAccount();

        account.revoke("amministratore-account", NOW);

        assertThat(account.isActive()).isFalse();
        assertThat(account.getRevokedBy()).isEqualTo("amministratore-account");
        assertThat(account.getRevokedAt()).isEqualTo(NOW);
    }

    @Test
    void revocationIsFinal() {
        UserAccount account = optAccount();
        account.revoke("amministratore-account", NOW);

        assertThatThrownBy(() -> account.revoke("amministratore-account", NOW.plusSeconds(60)))
            .isInstanceOf(IllegalStateException.class);
        assertThat(account.getRevokedAt()).isEqualTo(NOW);
    }

    @Test
    void revocationRequiresAnAuthor() {
        UserAccount account = optAccount();

        assertThatThrownBy(() -> account.revoke(" ", NOW)).isInstanceOf(IllegalArgumentException.class);
        assertThat(account.isActive()).isTrue();
    }

    @Test
    void emailChangeIsNormalizedAndTracked() {
        UserAccount account = optAccount();

        account.changeEmail(" Nuova@Example.org ", "amministratore-account", NOW);

        assertThat(account.getEmail()).isEqualTo("nuova@example.org");
        assertThat(account.getUpdatedBy()).isEqualTo("amministratore-account");
        assertThat(account.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void invalidEmailIsRejected() {
        UserAccount account = optAccount();

        assertThatThrownBy(() -> account.changeEmail("senza-chiocciola", "amministratore-account", NOW))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(account.getEmail()).isEqualTo("opt@example.org");
        assertThat(account.getUpdatedBy()).isNull();
    }
}
