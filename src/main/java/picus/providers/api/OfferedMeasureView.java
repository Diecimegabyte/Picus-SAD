package picus.providers.api;

import java.util.Set;
import java.util.UUID;

/**
 * Vista di sola lettura di una misura erogata da un'OPT con relativa capacità di erogazione (US-05).
 *
 * <p>Non contiene dati identificativi di assistiti (QS-03).
 *
 * @param id identificativo dell'erogazione
 * @param organizationId identificativo dell'OPT erogatrice
 * @param measureId identificativo della misura di sostegno a catalogo
 * @param measureName nome leggibile della misura (denormalizzato dal catalogo)
 * @param slots insieme degli slot settimanali in cui la misura è erogabile
 */
public record OfferedMeasureView(
    UUID id,
    UUID organizationId,
    UUID measureId,
    String measureName,
    Set<WeeklySlotView> slots
) {
}
