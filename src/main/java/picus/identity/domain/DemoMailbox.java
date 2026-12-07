package picus.identity.domain;

import java.time.Instant;
import java.util.List;

/**
 * Contratto di dominio per accedere alle email ricevute dal server SMTP locale di test nella demo (#159).
 */
public interface DemoMailbox {

    record ReceivedEmail(
            Instant receivedAt,
            String from,
            List<String> recipients,
            String rawContent,
            String resetLink) {
    }

    /** Restituisce le ultime email ricevute (dalla più recente alla meno recente) senza svuotare il buffer. */
    List<ReceivedEmail> recentMessages();

    /** Restituisce e svuota le email ricevute in memoria. */
    List<ReceivedEmail> drainMessages();

    /** Svuota tutte le email conservate in memoria. */
    void clear();
}