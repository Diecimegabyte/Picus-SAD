package picus.requests.application;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pagina «Notifiche» dell'OPT: esiti (US-14) e appuntamenti (US-42) insieme. «Segna tutte come viste» è un solo caso
 * d'uso in una sola transazione: o diventano viste entrambe le categorie o nessuna, e le letture con blocco dei due
 * servizi mettono in fila gli invii contemporanei dello stesso utente.
 */
@Service
@RequiredArgsConstructor
public class OptNotificationsService {
    private final OutcomeNotificationService outcomes;
    private final AppointmentNotificationService appointments;

    /** @return quante notifiche erano nuove, esiti e appuntamenti */
    @Transactional
    public int markAllSeen() {
        return outcomes.markAllSeen() + appointments.markAllSeen();
    }
}
