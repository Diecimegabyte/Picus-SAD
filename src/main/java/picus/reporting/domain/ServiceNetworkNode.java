package picus.reporting.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Nodi della rete dei servizi territoriali attivabili nella scheda trimestrale dell'operatore (US-15 AC 1, OQ-06).
 */
@Getter
@RequiredArgsConstructor
public enum ServiceNetworkNode {

    SERVIZI_SOCIALI_COMUNALI("Servizi Sociali comunali"),
    ASL_SERVIZI_SANITARI("ASL / Distretto sanitario / Consultori"),
    CENTRI_PER_IMPIEGO("Centri per l'Impiego e formazione"),
    SCUOLE_ISTRUZIONE("Istituti scolastici e servizi educativi"),
    ETS_TERZO_SETTORE("Enti del Terzo Settore, parrocchie e volontariato"),
    SPORTELLI_LEGALI_ANTIVIOLENZA("Sportelli legali / Centri antiviolenza"),
    ALTRO("Altra rete territoriale"),
    NESSUN_RACCORDO("Nessun raccordo esterno attivato nel trimestre");

    private final String label;
}
