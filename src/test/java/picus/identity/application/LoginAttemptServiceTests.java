package picus.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import picus.identity.infrastructure.AdjustableClock;

/** Blocco temporaneo dopo troppi accessi falliti per coppia identificativo e IP (#157). */
class LoginAttemptServiceTests {

    private static final String IP = "203.0.113.10";
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final Duration LOCK = Duration.ofMinutes(10);

    private final AdjustableClock clock = new AdjustableClock(Instant.parse("2026-12-10T09:00:00Z"));
    private final LoginAttemptService attempts = new LoginAttemptService(3, WINDOW, LOCK, 100, clock);

    @Test
    void thePairIsBlockedOnlyWhenTheThresholdIsReached() {
        attempts.recordFailure("mario", IP);
        attempts.recordFailure("mario", IP);
        assertThat(attempts.blockedFor("mario", IP)).isEmpty();

        attempts.recordFailure("mario", IP);

        assertThat(attempts.blockedFor("mario", IP)).contains(LOCK);
    }

    @Test
    void theBlockEndsAfterTheLockDurationAndTheCountStartsAgain() {
        fail(3, "mario", IP);
        clock.advance(LOCK.minusSeconds(1));
        assertThat(attempts.blockedFor("mario", IP)).contains(Duration.ofSeconds(1));

        clock.advance(Duration.ofSeconds(1));
        assertThat(attempts.blockedFor("mario", IP)).isEmpty();

        // Dopo il blocco si riparte da zero: un solo errore non blocca di nuovo.
        attempts.recordFailure("mario", IP);
        assertThat(attempts.blockedFor("mario", IP)).isEmpty();
    }

    @Test
    void failuresOutsideTheWindowAreForgotten() {
        fail(2, "mario", IP);
        clock.advance(WINDOW);
        attempts.recordFailure("mario", IP);

        assertThat(attempts.blockedFor("mario", IP)).isEmpty();
    }

    @Test
    void aSuccessfulLoginClearsTheFailures() {
        fail(2, "mario", IP);
        attempts.recordSuccess("mario", IP);
        fail(2, "mario", IP);

        assertThat(attempts.blockedFor("mario", IP)).isEmpty();
    }

    @Test
    void otherUsersAndOtherAddressesAreNotBlocked() {
        fail(3, "mario", IP);

        // Più operatori della stessa sede dietro lo stesso IP non si bloccano a vicenda.
        assertThat(attempts.blockedFor("anna", IP)).isEmpty();
        assertThat(attempts.blockedFor("mario", "198.51.100.7")).isEmpty();
    }

    @Test
    void theIdentifierIsComparedWithoutCaseAndSurroundingSpaces() {
        attempts.recordFailure("Mario", IP);
        attempts.recordFailure(" mario ", IP);
        attempts.recordFailure("MARIO", IP);

        assertThat(attempts.blockedFor("mario", IP)).isPresent();
    }

    @Test
    void aMissingIdentifierIsCountedLikeAnyOther() {
        fail(3, null, IP);

        assertThat(attempts.blockedFor(null, IP)).isPresent();
        assertThat(attempts.blockedFor("mario", IP)).isEmpty();
    }

    @Test
    void whenTheMapIsFullExpiredPairsAreRemovedAndNewPairsAreNotTracked() {
        LoginAttemptService small = new LoginAttemptService(1, WINDOW, LOCK, 2, clock);
        small.recordFailure("a", IP);
        small.recordFailure("b", IP);

        // Piena e senza voci scadute: la coppia nuova non viene contata.
        small.recordFailure("c", IP);
        assertThat(small.blockedFor("c", IP)).isEmpty();

        // Finiti i blocchi, le voci scadute lasciano posto alle nuove.
        clock.advance(LOCK);
        small.recordFailure("c", IP);
        assertThat(small.blockedFor("c", IP)).isPresent();
    }

    @Test
    void invalidThresholdsAreRejected() {
        assertThatThrownBy(() -> new LoginAttemptService(0, WINDOW, LOCK, 100, clock))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LoginAttemptService(3, Duration.ZERO, LOCK, 100, clock))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LoginAttemptService(3, WINDOW, Duration.ofSeconds(-1), 100, clock))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LoginAttemptService(3, WINDOW, LOCK, 0, clock))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private void fail(int times, String identifier, String address) {
        for (int i = 0; i < times; i++) {
            attempts.recordFailure(identifier, address);
        }
    }
}
