package picus.providers.application;

import java.util.Set;
import java.util.UUID;

/**
 * Comando per modificare una scheda operatore (US-06). Contatti e comuni non si applicano sempre:
 * vedi {@link OperatorSheetService#updateSheet}.
 *
 * @param qualification qualifica professionale
 * @param inPerson lavora in presenza
 * @param remote lavora a distanza
 * @param fullName nome e cognome, solo operatori senza account
 * @param phone telefono, solo operatori senza account
 * @param email email, solo operatori senza account
 * @param municipalityCode codice ISTAT del comune principale
 * @param coveredMunicipalityCodes altri comuni coperti, codici ISTAT
 * @param measureIds misure erogate a catalogo
 */
public record UpdateOperatorSheetCommand(String qualification, boolean inPerson, boolean remote, String fullName,
                                         String phone, String email, String municipalityCode,
                                         Set<String> coveredMunicipalityCodes, Set<UUID> measureIds) {
}
