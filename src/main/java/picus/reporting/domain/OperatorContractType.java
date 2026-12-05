package picus.reporting.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipologie contrattuali ammesse dalla scheda operatore ufficiale (US-15, OQ-06).
 * Il nome della costante è il codice salvato nella scheda e inviato dal form; l'etichetta serve solo a form,
 * viste e CSV, quindi si può cambiare senza toccare i dati salvati.
 */
@Getter
@RequiredArgsConstructor
public enum OperatorContractType {
    FULL_TIME_INDETERMINATO("Dipendente full time - indeterminato"),
    PART_TIME_INDETERMINATO("Dipendente part-time - indeterminato"),
    FULL_TIME_DETERMINATO("Dipendente full time - determinato"),
    PART_TIME_DETERMINATO("Dipendente part-time - determinato"),
    CO_CO_CO("Contratto Co.Co.Co."),
    PRESTAZIONE_OPERA("Contratto di Prestazione d'opera"),
    PRESTAZIONE_OCCASIONALE("Prestazione occasionale");

    private final String label;
}
