package picus.reporting.domain;

import java.util.Arrays;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Aree e livelli ammessi dalla scheda operatore ufficiale (US-15, OQ-06). L'etichetta è il valore salvato nella
 * scheda e mostrato al Banco.
 */
@Getter
@RequiredArgsConstructor
public enum OperatorContractLevel {
    C3("Livello C3"),
    D1("Livello D1"),
    D2("Livello D2"),
    D3("Livello D3"),
    E1("Livello E1"),
    E2("Livello E2");

    private final String label;

    /** @return il livello con questa etichetta, se esiste */
    public static Optional<OperatorContractLevel> fromLabel(String label) {
        return Arrays.stream(values()).filter(l -> l.label.equals(label)).findFirst();
    }
}
