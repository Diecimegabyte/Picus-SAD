package picus.organizations.application;

import java.time.Instant;
import java.util.UUID;

/**
 * Anagrafica di una OPT mostrata all'Amministratore Account (US-01, US-34). Resta interna al modulo.
 *
 * @param id identificativo dell'OPT
 * @param name ragione sociale
 * @param municipality comune
 * @param municipalityCode codice ISTAT del comune
 * @param address indirizzo
 * @param taxCode codice fiscale
 * @param contactPerson referente
 * @param contacts contatti (telefono, email o PEC), {@code null} se non indicati
 * @param category tipologia dell'OPT per i gruppi di destinatari (US-24), {@code null} se non indicata
 * @param updatedBy username dell'ultimo che l'ha modificata, {@code null} se mai modificata
 * @param updatedAt data dell'ultima modifica, {@code null} se mai modificata
 */
public record OptDetails(
        UUID id,
        String name,
        String municipality,
        String municipalityCode,
        String address,
        String taxCode,
        String contactPerson,
        String contacts,
        String category,
        String updatedBy,
        Instant updatedAt) {

    /** Costruttore di compatibilità per i chiamanti precedenti a US-34. */
    public OptDetails(
            UUID id,
            String name,
            String municipality,
            String municipalityCode,
            String address,
            String taxCode,
            String contactPerson,
            String category,
            String updatedBy,
            Instant updatedAt) {
        this(id, name, municipality, municipalityCode, address, taxCode, contactPerson, null,
                category, updatedBy, updatedAt);
    }
}