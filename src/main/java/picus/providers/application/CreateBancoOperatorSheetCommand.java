package picus.providers.application;

import java.util.Set;
import java.util.UUID;

/**
 * Comando per creare la scheda di un Operatore pagato dal Banco (US-06).
 *
 * @param accountUserId account dell'operatore
 * @param qualification qualifica professionale
 * @param inPerson lavora in presenza
 * @param remote lavora a distanza
 * @param municipalityCode codice ISTAT del comune principale
 * @param coveredMunicipalityCodes altri comuni coperti, codici ISTAT
 * @param measureIds misure erogate a catalogo
 */
public record CreateBancoOperatorSheetCommand(UUID accountUserId, String qualification, boolean inPerson,
                                              boolean remote, String municipalityCode,
                                              Set<String> coveredMunicipalityCodes, Set<UUID> measureIds) {
}
