package picus.identity.infrastructure;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import picus.identity.domain.LoginAttempts;

/**
 * Pulizia periodica dei contatori del blocco dei login e del limite per IP (#157).
 *
 * <p>Ogni minuto toglie dalla memoria le voci scadute, anche se username e IP non tornano più: restano al più un
 * minuto oltre la fine del blocco o della finestra, come dichiarato in {@code docs/architecture/13-protezione-dati.md}
 * (QS-03). La capacità massima delle mappe resta: quando una mappa è piena, la pulizia scatta anche all'inserimento.
 */
@Configuration
@EnableScheduling
public class ExpiredLimitsCleanup {

    /** Intervallo tra due pulizie; è anche il ritardo massimo con cui una voce scaduta lascia la memoria. */
    public static final String INTERVAL = "PT1M";

    private final ObjectProvider<LoginAttempts> loginAttempts;
    private final ObjectProvider<RequestRateLimiter> requestRateLimiter;

    public ExpiredLimitsCleanup(
            ObjectProvider<LoginAttempts> loginAttempts, ObjectProvider<RequestRateLimiter> requestRateLimiter) {
        this.loginAttempts = loginAttempts;
        this.requestRateLimiter = requestRateLimiter;
    }

    @Scheduled(fixedDelayString = INTERVAL, initialDelayString = INTERVAL)
    public void removeExpired() {
        loginAttempts.ifAvailable(LoginAttempts::removeExpired);
        requestRateLimiter.ifAvailable(RequestRateLimiter::removeExpired);
    }
}
