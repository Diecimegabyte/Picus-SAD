package picus.identity.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import picus.identity.domain.LoginAttempts;

/**
 * Blocco temporaneo dopo troppi accessi falliti per la stessa coppia identificativo e IP (#157).
 *
 * <p>Regola: dopo {@code max-failures} errori entro {@code window} la coppia è bloccata per {@code lock-duration}.
 * Un accesso riuscito azzera gli errori. Il conteggio è per coppia, non per solo IP: più operatori della stessa sede,
 * dietro lo stesso indirizzo, non si bloccano a vicenda. Le soglie sono ipotesi da validare
 * ({@code docs/sviluppo/05-matrice-ruolo-funzione.md}).
 *
 * <p>I contatori sono in memoria: valgono per una sola istanza, come previsto dal monolite a istanza singola
 * (ADR-001), e si azzerano al riavvio. La mappa ha una dimensione massima: quando è piena si tolgono le voci scadute,
 * e se resta piena la coppia nuova non viene contata, così molti IP diversi non esauriscono la memoria. Le voci
 * scadute si tolgono anche a mappa non piena con {@link #removeExpired()}, al primo passaggio utile della pulizia
 * periodica ({@code identity.infrastructure.ExpiredLimitsCleanup}). Ogni passaggio è pianificato 60 secondi dopo la
 * fine del precedente: una voce scaduta resta in memoria circa un minuto più la durata del passaggio, senza un
 * massimo garantito.
 *
 * <p>Fuori dal lock si aggiornano solo le coppie già presenti ({@code computeIfPresent}). Una coppia nuova entra solo
 * dentro {@code admission}, dove controllo della capacità e inserimento sono una sola operazione: con accessi
 * concorrenti la mappa non supera mai {@code maxTrackedPairs}.
 */
@Slf4j
@Service
public class LoginAttemptService implements LoginAttempts {

    private final int maxFailures;
    private final Duration window;
    private final Duration lockDuration;
    private final int maxTrackedPairs;
    private final Clock clock;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final AtomicBoolean fullWarningLogged = new AtomicBoolean();
    private final Object admission = new Object();

    @Autowired
    public LoginAttemptService(
            @Value("${picus.security.login-attempts.max-failures:5}") int maxFailures,
            @Value("${picus.security.login-attempts.window:15m}") Duration window,
            @Value("${picus.security.login-attempts.lock-duration:15m}") Duration lockDuration,
            @Value("${picus.security.login-attempts.max-tracked-pairs:10000}") int maxTrackedPairs,
            ObjectProvider<Clock> clock) {
        this(maxFailures, window, lockDuration, maxTrackedPairs, clock.getIfAvailable(Clock::systemUTC));
    }

    LoginAttemptService(int maxFailures, Duration window, Duration lockDuration, int maxTrackedPairs, Clock clock) {
        if (maxFailures < 1 || maxTrackedPairs < 1 || window.isNegative() || window.isZero()
                || lockDuration.isNegative() || lockDuration.isZero()) {
            throw new IllegalArgumentException("Soglie del blocco dei login non valide");
        }
        this.maxFailures = maxFailures;
        this.window = window;
        this.lockDuration = lockDuration;
        this.maxTrackedPairs = maxTrackedPairs;
        this.clock = Objects.requireNonNull(clock, "Orologio obbligatorio");
    }

    @Override
    public Optional<Duration> blockedFor(String identifier, String clientAddress) {
        Attempts current = attempts.get(key(identifier, clientAddress));
        Instant now = clock.instant();
        if (current == null || current.lockedUntil() == null || !now.isBefore(current.lockedUntil())) {
            return Optional.empty();
        }
        return Optional.of(Duration.between(now, current.lockedUntil()));
    }

    @Override
    public void recordFailure(String identifier, String clientAddress) {
        String key = key(identifier, clientAddress);
        Instant now = clock.instant();
        AtomicBoolean lockStarted = new AtomicBoolean();
        Attempts updated = attempts.computeIfPresent(key, (ignored, current) -> next(current, now, lockStarted));
        if (updated == null) {
            admitNewPair(key, now, lockStarted);
        }
        if (lockStarted.get()) {
            // Né l'identificativo né l'IP nel log (QS-03): basta sapere che il blocco è scattato.
            log.warn("Accesso bloccato per {} dopo {} tentativi falliti", lockDuration, maxFailures);
        }
    }

    @Override
    public void recordSuccess(String identifier, String clientAddress) {
        attempts.remove(key(identifier, clientAddress));
    }

    @Override
    public void removeExpired() {
        Instant now = clock.instant();
        // removeIf di ConcurrentHashMap toglie la voce solo se è ancora quella controllata: un errore registrato
        // nel frattempo non va perso.
        attempts.values().removeIf(entry -> entry.isExpiredAt(now, window));
        if (attempts.size() < maxTrackedPairs) {
            // C'è di nuovo posto: se la mappa si riempie ancora, l'avviso torna nel log.
            fullWarningLogged.set(false);
        }
    }

    /** Numero di coppie seguite; serve ai test della capacità. */
    int trackedPairs() {
        return attempts.size();
    }

    /** Inserisce la coppia se c'è posto; se la mappa resta piena la coppia non viene contata. */
    private void admitNewPair(String key, Instant now, AtomicBoolean lockStarted) {
        synchronized (admission) {
            if (attempts.computeIfPresent(key, (ignored, current) -> next(current, now, lockStarted)) != null
                    || !hasRoomForANewPair()) {
                return;
            }
            attempts.put(key, next(null, now, lockStarted));
        }
    }

    private Attempts next(Attempts current, Instant now, AtomicBoolean lockStarted) {
        Attempts updated = next(current, now);
        lockStarted.set(updated.lockedUntil() != null && (current == null || current.lockedUntil() == null
                || current.isExpiredAt(now, window)));
        return updated;
    }

    private Attempts next(Attempts current, Instant now) {
        if (current == null || current.isExpiredAt(now, window)) {
            return Attempts.first(now, maxFailures, lockDuration);
        }
        if (current.lockedUntil() != null) {
            return current;
        }
        int failures = current.failures() + 1;
        Instant lockedUntil = failures >= maxFailures ? now.plus(lockDuration) : null;
        return new Attempts(failures, current.windowStart(), lockedUntil);
    }

    private boolean hasRoomForANewPair() {
        if (attempts.size() < maxTrackedPairs) {
            return true;
        }
        removeExpired();
        if (attempts.size() < maxTrackedPairs) {
            return true;
        }
        if (fullWarningLogged.compareAndSet(false, true)) {
            log.warn("Troppe coppie di accesso da seguire ({}): le nuove non vengono contate", maxTrackedPairs);
        }
        return false;
    }

    private static String key(String identifier, String clientAddress) {
        String normalized = identifier == null ? "" : identifier.trim().toLowerCase(Locale.ROOT);
        return normalized + '\n' + (clientAddress == null ? "" : clientAddress);
    }

    /** Errori nella finestra corrente; {@code lockedUntil} è valorizzato quando la coppia è bloccata. */
    private record Attempts(int failures, Instant windowStart, Instant lockedUntil) {

        static Attempts first(Instant now, int maxFailures, Duration lockDuration) {
            return new Attempts(1, now, maxFailures == 1 ? now.plus(lockDuration) : null);
        }

        /** Scaduta quando il blocco è finito o, senza blocco, quando la finestra è passata. */
        boolean isExpiredAt(Instant now, Duration window) {
            return lockedUntil != null ? !now.isBefore(lockedUntil) : !now.isBefore(windowStart.plus(window));
        }
    }
}
