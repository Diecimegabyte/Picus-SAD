package picus.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PasswordResetTokenTests {

    private static final Instant EXPIRES = Instant.parse("2026-11-14T10:30:00Z");

    @Test
    void usableBeforeExpiry() {
        PasswordResetToken token = new PasswordResetToken("hash", UUID.randomUUID(), EXPIRES);

        assertThat(token.isUsableAt(EXPIRES.minusSeconds(1))).isTrue();
    }

    @Test
    void notUsableAtOrAfterExpiry() {
        PasswordResetToken token = new PasswordResetToken("hash", UUID.randomUUID(), EXPIRES);

        assertThat(token.isUsableAt(EXPIRES)).isFalse();
        assertThat(token.isUsableAt(EXPIRES.plusSeconds(1))).isFalse();
    }

    @Test
    void notUsableAfterMarkedUsed() {
        PasswordResetToken token = new PasswordResetToken("hash", UUID.randomUUID(), EXPIRES);

        token.markUsed();

        assertThat(token.isUsableAt(EXPIRES.minusSeconds(1))).isFalse();
    }
}
