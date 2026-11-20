package picus.requests.application;

import java.time.Instant;
import java.util.UUID;
import picus.requests.domain.RecipientType;
import picus.requests.domain.RequestStatus;

/**
 * Riga dell'elenco Banco. L'identificativo serve solo nei link; il testo mostra il numero di arrivo.
 *
 * @param id identificativo della richiesta, solo per l'URL
 * @param number numero persistente assegnato dal database, distinto dalla posizione FIFO
 * @param canOpen true se la pratica si può aprire: sempre, tranne le Inviate che non sono in testa alla coda
 * @param queuePosition posizione in coda (1 = prima) per le Inviate; null per le altre
 * @param waitingDays giorni interi trascorsi dall'arrivo, calcolati dal servizio
 */
public record BancoRequestRow(UUID id, Long number, String measureName, RecipientType recipientType,
        Instant arrivedAt, RequestStatus status, boolean canOpen, Integer queuePosition, long waitingDays) {
    public String reference() { return RequestReference.format(number); }
}
