package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

/** Limite generale di richieste per IP in finestre fisse (#157). */
class RequestRateLimiterTests {

    private static final String IP = "203.0.113.10";
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final AdjustableClock clock = new AdjustableClock(Instant.parse("2026-12-10T09:00:00Z"));
    private final RequestRateLimiter limiter = new RequestRateLimiter(3, WINDOW, 100, clock);

    @Test
    void requestsOverTheLimitWaitForTheEndOfTheWindow() {
        assertThat(limiter.tryAcquire(IP)).isEmpty();
        assertThat(limiter.tryAcquire(IP)).isEmpty();
        clock.advance(Duration.ofSeconds(20));
        assertThat(limiter.tryAcquire(IP)).isEmpty();

        assertThat(limiter.tryAcquire(IP)).contains(Duration.ofSeconds(40));

        clock.advance(Duration.ofSeconds(40));
        assertThat(limiter.tryAcquire(IP)).isEmpty();
    }

    @Test
    void eachAddressHasItsOwnCount() {
        for (int i = 0; i < 3; i++) {
            limiter.tryAcquire(IP);
        }

        assertThat(limiter.tryAcquire(IP)).isPresent();
        assertThat(limiter.tryAcquire("198.51.100.7")).isEmpty();
    }

    @Test
    void whenTheMapIsFullNewAddressesPassUntilOldWindowsEnd() {
        RequestRateLimiter small = new RequestRateLimiter(1, WINDOW, 1, clock);
        small.tryAcquire(IP);

        // Piena: il nuovo indirizzo passa senza essere contato.
        assertThat(small.tryAcquire("198.51.100.7")).isEmpty();
        assertThat(small.tryAcquire("198.51.100.7")).isEmpty();

        // Finita la finestra del primo indirizzo, il nuovo viene contato.
        clock.advance(WINDOW);
        assertThat(small.tryAcquire("198.51.100.7")).isEmpty();
        assertThat(small.tryAcquire("198.51.100.7")).isPresent();
    }

    @Test
    void concurrentNewAddressesNeverExceedTheCapacity() throws Exception {
        for (int round = 0; round < 50; round++) {
            RequestRateLimiter onePlace = new RequestRateLimiter(5, WINDOW, 1, clock);
            String prefix = "10." + round + ".0.";
            int threads = 32;
            ExecutorService executor = Executors.newFixedThreadPool(threads);
            try {
                CountDownLatch ready = new CountDownLatch(threads);
                CountDownLatch start = new CountDownLatch(1);
                List<Future<?>> calls = new ArrayList<>();
                for (int i = 0; i < threads; i++) {
                    String address = prefix + i;
                    calls.add(executor.submit(() -> {
                        ready.countDown();
                        start.await();
                        return onePlace.tryAcquire(address);
                    }));
                }
                ready.await();
                start.countDown();
                for (Future<?> call : calls) {
                    call.get();
                }
            } finally {
                executor.shutdownNow();
            }

            assertThat(onePlace.trackedAddresses()).isEqualTo(1);
            clock.advance(WINDOW);
        }
    }

    @Test
    void endedWindowsLeaveMemoryEvenWhenTheMapIsNotFull() {
        limiter.tryAcquire(IP);
        clock.advance(Duration.ofSeconds(30));
        limiter.tryAcquire("198.51.100.7");

        limiter.removeExpired();
        assertThat(limiter.trackedAddresses()).isEqualTo(2);

        clock.advance(Duration.ofSeconds(30));
        limiter.removeExpired();
        assertThat(limiter.trackedAddresses()).isEqualTo(1);

        clock.advance(Duration.ofSeconds(30));
        limiter.removeExpired();
        assertThat(limiter.trackedAddresses()).isZero();
    }

    @Test
    void invalidThresholdsAreRejected() {
        assertThatThrownBy(() -> new RequestRateLimiter(0, WINDOW, 100, clock))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RequestRateLimiter(3, Duration.ZERO, 100, clock))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RequestRateLimiter(3, WINDOW, 0, clock))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
