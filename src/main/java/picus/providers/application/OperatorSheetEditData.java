package picus.providers.application;

import java.util.Set;
import java.util.UUID;

/**
 * Dati per il form di modifica di una scheda operatore (US-06): la vista, il comune principale come codice ISTAT,
 * i comuni coperti e le misure, che la vista non porta.
 *
 * @param view scheda come la vede il Banco
 * @param municipalityCode codice ISTAT del comune principale, o {@code null} se non risolve
 * @param coveredMunicipalityCodes codici ISTAT dei comuni coperti
 * @param measureIds misure erogate a catalogo
 */
public record OperatorSheetEditData(OperatorSheetView view, String municipalityCode,
                                    Set<String> coveredMunicipalityCodes, Set<UUID> measureIds) {
}
