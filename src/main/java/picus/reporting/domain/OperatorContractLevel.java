package picus.reporting.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Aree e livelli ammessi dalla scheda operatore ufficiale (US-15, OQ-06).
 * Il nome della costante è il codice salvato nella scheda e inviato dal form; l'etichetta serve solo a form,
 * viste e CSV, quindi si può cambiare senza toccare i dati salvati.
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
}
