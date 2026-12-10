package picus.identity.infrastructure;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;

/**
 * Conta le richieste di ogni indirizzo IP in finestre fisse e dice quando un IP ha superato il limite (#157).
 *
 * <p>I contatori sono in memoria e valgono per una sola istanza (ADR-001). La mappa ha una dimensione massima: quando
 * è piena si tolgono le finestre finite, e se resta piena l'IP nuovo passa senza essere contato. Così un attacco da
 * molti IP non esaurisce la memoria; contro quell'attacco il limite per IP non servirebbe comunque.
 */
@Slf4j
public class RequestRateLimiter {

    private final int maxRequests;
    private final Duration window;
    private final int maxTrackedAddresses;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicBoolean fullWarningLogged = new AtomicBoolean();

    public RequestRateLimiter(int maxRequests, Duration window, int maxTrackedAddresses, Clock clock) {
        if (maxRequests < 1 || maxTrackedAddresses < 1 || window.isNegative() || window.isZero()) {
            throw new IllegalArgumentException("Soglie del limite di richieste non valide");
        }
        this.maxRequests = maxRequests;
        this.window = window;
        this.maxTrackedAddresses = maxTrackedAddresses;
        this.clock = Objects.requireNonNull(clock, "Orologio obbligatorio");
    }

    /**
     * Conta una richiesta dell'indirizzo.
     *
     * @return vuoto se la richiesta rientra nel limite, altrimenti quanto manca alla fine della finestra
     */
    public Optional<Duration> tryAcquire(String clientAddress) {
        String key = clientAddress == null ? "" : clientAddress;
        Instant now = clock.instant();
        if (!windows.containsKey(key) && !hasRoomForANewAddress(now)) {
            return Optional.empty();
        }
        Window current = windows.compute(key, (ignored, existing) ->
                existing == null || !now.isBefore(existing.end()) ? new Window(now.plus(window), 1) : existing.next());
        if (current.requests() <= maxRequests) {
            return Optional.empty();
        }
        Duration remaining = Duration.between(now, current.end());
        return Optional.of(remaining.isNegative() ? Duration.ZERO : remaining);
    }

    private boolean hasRoomForANewAddress(Instant now) {
        if (windows.size() < maxTrackedAddresses) {
            return true;
        }
        windows.values().removeIf(entry -> !now.isBefore(entry.end()));
        if (windows.size() < maxTrackedAddresses) {
            return true;
        }
        if (fullWarningLogged.compareAndSet(false, true)) {
            log.warn("Troppi indirizzi da seguire ({}): i nuovi non vengono contati", maxTrackedAddresses);
        }
        return false;
    }

    private record Window(Instant end, long requests) {
        Window next() {
            return new Window(end, requests + 1);
        }
    }
}
