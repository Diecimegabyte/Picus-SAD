package picus.reporting.domain;

import java.util.Arrays;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipologie contrattuali ammesse dalla scheda operatore ufficiale (US-15, OQ-06). L'etichetta è il valore
 * salvato nella scheda e mostrato al Banco.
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

    /** @return la tipologia con questa etichetta, se esiste */
    public static Optional<OperatorContractType> fromLabel(String label) {
        return Arrays.stream(values()).filter(t -> t.label.equals(label)).findFirst();
    }
}
