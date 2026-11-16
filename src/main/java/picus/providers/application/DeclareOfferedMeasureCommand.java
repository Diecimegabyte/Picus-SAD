package picus.providers.application;

import java.util.Set;
import java.util.UUID;

/**
 * Comando per dichiarare o aggiornare le misure erogate da un'OPT (US-05).
 *
 * <p>Non contiene l'identificativo dell'OPT per ragioni di sicurezza e isolamento (QS-01):
 * l'organizzazione viene sempre ricavata dall'utente autenticato.
 *
 * @param measureId identificativo della misura di sostegno a catalogo
 * @param slots insieme degli slot settimanali di disponibilità
 */
public record DeclareOfferedMeasureCommand(UUID measureId, Set<WeeklySlotDto> slots) {
}
