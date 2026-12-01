package picus.reporting.application;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import picus.reporting.domain.SubmissionStatus;

/**
 * Stato visualizzato per una consegna trimestrale (dati quantitativi OPT e schede operatori, ADR-011).
 *
 * <p>{@link #EXPIRED} non è persistito: indica una consegna non inviata dopo la scadenza indicativa. È solo
 * un'etichetta: l'invio resta consentito e viene marcato «Oltre scadenza».
 */
@Getter
@RequiredArgsConstructor
public enum SectionOneDisplayStatus {

    MISSING("Mancante"),
    DRAFT("Bozza"),
    EXPIRED("Scaduta"),
    SUBMITTED("Inviata");

    private final String label;

    /**
     * Calcola lo stato da mostrare a partire da quello salvato e dalla scadenza.
     *
     * @param persisted stato salvato, {@code null} se non esiste ancora nessuna consegna
     * @param deadlinePassed {@code true} se la scadenza indicativa del trimestre è superata
     * @return stato da mostrare
     */
    public static SectionOneDisplayStatus of(SubmissionStatus persisted, boolean deadlinePassed) {
        if (persisted == SubmissionStatus.SUBMITTED) {
            return SUBMITTED;
        }
        if (deadlinePassed) {
            return EXPIRED;
        }
        return persisted == null ? MISSING : DRAFT;
    }
}
