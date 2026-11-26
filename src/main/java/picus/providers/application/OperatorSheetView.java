package picus.providers.application;

import java.util.List;
import java.util.UUID;
import picus.providers.domain.OperatorSheetCategory;

/**
 * Scheda operatore come la vede il Banco (US-06).
 *
 * @param id identificativo della scheda
 * @param category categoria della scheda
 * @param fullName nome e cognome, o «Account non disponibile»
 * @param typologyLabel tipologia mostrata (es. «Interno pagato dal Banco»)
 * @param organizationName OPT di appartenenza, solo per gli operatori delle OPT
 * @param qualification qualifica professionale
 * @param municipality comune operativo
 * @param coveredMunicipalities altri comuni coperti, per nome
 * @param inPerson lavora in presenza
 * @param remote lavora a distanza
 * @param measureNames misure erogate, per nome
 * @param phone telefono
 * @param email email di contatto
 * @param contactsEditable i contatti si modificano qui
 * @param modeEditable la modalità di lavoro si modifica qui
 * @param coverageEditable comuni e misure si modificano qui
 */
public record OperatorSheetView(
        UUID id,
        OperatorSheetCategory category,
        String fullName,
        String typologyLabel,
        String organizationName,
        String qualification,
        String municipality,
        List<String> coveredMunicipalities,
        boolean inPerson,
        boolean remote,
        List<String> measureNames,
        String phone,
        String email,
        boolean contactsEditable,
        boolean modeEditable,
        boolean coverageEditable) {
}
