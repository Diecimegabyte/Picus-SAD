package picus.identity.domain;

import java.time.Duration;
import java.util.Optional;

/**
 * Tentativi di accesso falliti per coppia identificativo e indirizzo del client (#157). Dopo troppi errori la coppia
 * resta bloccata per un po', anche se poi arriva la password giusta: così chi prova le password a ripetizione non
 * può indovinarla.
 *
 * <p>È una porta del dominio: la implementa l'application service e la usano i componenti di Spring Security in
 * {@code infrastructure}, che non possono dipendere da {@code application} (regola 3 di
 * {@code docs/architecture/03-module-view.md}).
 */
public interface LoginAttempts {

    /**
     * @param identifier username o email scritti nel modulo di accesso (può essere {@code null})
     * @param clientAddress indirizzo IP del client
     * @return quanto manca alla fine del blocco, oppure vuoto se la coppia può tentare l'accesso
     */
    Optional<Duration> blockedFor(String identifier, String clientAddress);

    /** Registra un accesso fallito; al tentativo che raggiunge la soglia la coppia viene bloccata. */
    void recordFailure(String identifier, String clientAddress);

    /** Registra un accesso riuscito: azzera gli errori della coppia. */
    void recordSuccess(String identifier, String clientAddress);

    /**
     * Toglie dalla memoria le coppie scadute (blocco finito o finestra passata), anche se non tornano più: username e
     * IP non restano oltre la durata dichiarata (QS-03). Va chiamato a intervalli regolari.
     */
    void removeExpired();
}
