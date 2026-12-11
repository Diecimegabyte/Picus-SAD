package picus.organizations.application;

import java.time.Instant;
import java.util.UUID;

/**
 * Anagrafica di una OPT mostrata all'Amministratore Account (US-01, US-34). Resta interna al modulo.
 */
public record OptDetails(
        UUID id,
        Long version,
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

    /** Costruttore di compatibilità con contatti senza versione esplicita. */
    public OptDetails(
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
        this(id, null, name, municipality, municipalityCode, address, taxCode, contactPerson, contacts,
                category, updatedBy, updatedAt);
    }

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
        this(id, null, name, municipality, municipalityCode, address, taxCode, contactPerson, null,
                category, updatedBy, updatedAt);
    }
}