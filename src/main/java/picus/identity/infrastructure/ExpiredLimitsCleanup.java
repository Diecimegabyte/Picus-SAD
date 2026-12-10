package picus.identity.infrastructure;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import picus.identity.domain.LoginAttempts;

/**
 * Pulizia periodica dei contatori del blocco dei login e del limite per IP (#157).
 *
 * <p>Toglie dalla memoria le voci scadute al primo passaggio utile, anche se username e IP non tornano più e la mappa
 * non è piena (QS-03, {@code docs/architecture/13-protezione-dati.md}). I passaggi usano {@code fixedDelay}: il
 * successivo è pianificato {@link #INTERVAL} dopo la fine del precedente. Una voce che scade subito dopo un passaggio
 * resta quindi in memoria circa un minuto più la durata del passaggio, più un eventuale ritardo dello scheduler:
 * il minuto è il ritardo configurato tra i giri, non un massimo garantito. La capacità massima delle mappe resta:
 * quando una mappa è piena, la pulizia scatta anche all'inserimento.
 */
@Configuration
@EnableScheduling
public class ExpiredLimitsCleanup {

    /** Ritardo tra la fine di un passaggio e l'inizio del successivo ({@code fixedDelay}). */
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
