package picus.providers.application;

import java.util.Set;
import java.util.UUID;

/**
 * Comando per creare la scheda di un operatore messo a disposizione da un'OPT (US-06).
 *
 * @param organizationId OPT di appartenenza
 * @param fullName nome e cognome
 * @param phone telefono
 * @param email email di contatto
 * @param qualification qualifica professionale
 * @param municipalityCode codice ISTAT del comune principale
 * @param coveredMunicipalityCodes altri comuni coperti, codici ISTAT
 * @param measureIds misure erogate a catalogo
 */
public record CreateOptOperatorSheetCommand(UUID organizationId, String fullName, String phone, String email,
                                            String qualification, String municipalityCode,
                                            Set<String> coveredMunicipalityCodes, Set<UUID> measureIds) {
}
