package picus.reporting.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Categorie di destinatari previste per i dati quantitativi di Sezione 1 (US-21, US-15 AC 2, OQ-06/OQ-14).
 *
 * <p>Le categorie sono sovrapponibili: la stessa persona può essere contata in più colonne
 * (es. una persona anziana straniera), quindi i conteggi non vanno sommati tra categorie
 * come totale di persone distinte.
 */
@Getter
@RequiredArgsConstructor
public enum SectionOneCategory {

    DONNE("Donne", "Genere"),
    UOMINI("Uomini", "Genere"),
    MINORI("Minori (under 18)", "Età"),
    ANZIANI("Anziani (over 65)", "Età"),
    PERSONE_CON_DISABILITA("Persone con disabilità", "Condizione"),
    STRANIERI("Cittadini stranieri / migranti", "Condizione"),
    SENZA_DIMORA("Persone senza dimora", "Condizione"),
    ACCOMPAGNATI_AI_SERVIZI("Persone accompagnate ai servizi", "Condizione");

    private final String label;
    private final String groupLabel;
}
