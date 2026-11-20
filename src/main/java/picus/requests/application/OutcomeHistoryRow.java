package picus.requests.application;

import java.time.Instant;
import java.util.UUID;
import picus.requests.domain.RequestStatus;

/**
 * Esito definitivo di una richiesta dell'OPT, con la data della decisione. Non contiene nessun erogatore né
 * candidato: l'OPT vede l'esito, non chi ha risposto.
 *
 * @param requestId identificativo della richiesta, solo per l'URL
 * @param reference numero pubblico della richiesta
 * @param measureName nome della misura
 * @param outcome {@link RequestStatus#ACCETTATA} o {@link RequestStatus#RIFIUTATA}
 * @param decidedAt data della decisione finale, {@code null} per le richieste senza data registrata
 */
public record OutcomeHistoryRow(UUID requestId, String reference, String measureName, RequestStatus outcome,
        Instant decidedAt) { }
