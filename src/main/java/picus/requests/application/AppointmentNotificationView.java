package picus.requests.application;

import java.time.Instant;
import java.util.UUID;
import picus.requests.domain.AppointmentMode;
import picus.requests.domain.AppointmentNotification;

/**
 * Notifica dell'appuntamento per la pagina (US-42, US-41): data, ora, modalità, tipo di evento (fissato o svolto) e il
 * dettaglio a cui porta.
 *
 * @param detailPath dettaglio della pratica per chi legge: la richiesta dell'OPT oppure la richiesta assegnata
 */
public record AppointmentNotificationView(
        UUID id,
        UUID requestId,
        String reference,
        AppointmentNotification.Kind kind,
        Instant startsAt,
        AppointmentMode mode,
        String detailPath,
        Instant createdAt,
        boolean unseen) {
}
