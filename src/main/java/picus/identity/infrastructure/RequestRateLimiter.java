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
 *
 * <p>Fuori dal lock si aggiornano solo le finestre già presenti ({@code computeIfPresent}). Un indirizzo nuovo entra
 * solo dentro {@code admission}, dove controllo della capacità e inserimento sono una sola operazione: con accessi
 * concorrenti la mappa non supera mai {@code maxTrackedAddresses}.
 */
@Slf4j
public class RequestRateLimiter {

    private final int maxRequests;
    private final Duration window;
    private final int maxTrackedAddresses;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicBoolean fullWarningLogged = new AtomicBoolean();
    private final Object admission = new Object();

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
        Window current = windows.computeIfPresent(key, (ignored, existing) -> advance(existing, now));
        if (current == null) {
            current = admitNewAddress(key, now);
        }
        if (current == null || current.requests() <= maxRequests) {
            return Optional.empty();
        }
        Duration remaining = Duration.between(now, current.end());
        return Optional.of(remaining.isNegative() ? Duration.ZERO : remaining);
    }

    /**
     * Toglie le finestre finite, anche di indirizzi che non tornano più (QS-03). Lo chiama {@link ExpiredLimitsCleanup}
     * a ogni passaggio, pianificato 60 secondi dopo la fine del precedente.
     */
    public void removeExpired() {
        Instant now = clock.instant();
        windows.values().removeIf(entry -> !now.isBefore(entry.end()));
        if (windows.size() < maxTrackedAddresses) {
            // C'è di nuovo posto: se la mappa si riempie ancora, l'avviso torna nel log.
            fullWarningLogged.set(false);
        }
    }

    /** Numero di indirizzi seguiti; serve ai test della capacità. */
    int trackedAddresses() {
        return windows.size();
    }

    private Window advance(Window existing, Instant now) {
        return now.isBefore(existing.end()) ? existing.next() : new Window(now.plus(window), 1);
    }

    /** Inserisce l'indirizzo se c'è posto; {@code null} se la mappa resta piena e l'indirizzo non va contato. */
    private Window admitNewAddress(String key, Instant now) {
        synchronized (admission) {
            Window existing = windows.computeIfPresent(key, (ignored, current) -> advance(current, now));
            if (existing != null) {
                return existing;
            }
            if (!hasRoomForANewAddress()) {
                return null;
            }
            Window first = new Window(now.plus(window), 1);
            windows.put(key, first);
            return first;
        }
    }

    private boolean hasRoomForANewAddress() {
        if (windows.size() < maxTrackedAddresses) {
            return true;
        }
        removeExpired();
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
