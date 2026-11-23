package picus.organizations.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Anagrafica di un'organizzazione del sistema PICUS.
 *
 * <p>Per le OPT contiene i dati richiesti da US-01 (criterio 1): ragione sociale, comune, indirizzo,
 * codice fiscale e referente. Ogni modifica registra autore e data (QS-02).
 */
@Entity
@Table(name = "organizations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Organization {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 6)
    private String municipalityCode;

    @Column(nullable = false)
    private String municipality;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String taxCode;

    @Column(nullable = false)
    private String contactPerson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private OrganizationKind type;

    @Column(length = 100)
    private String updatedBy;

    private Instant updatedAt;

    /**
     * Crea un'organizzazione con un nuovo identificativo.
     *
     * @param name ragione sociale
     * @param municipalityCode codice ISTAT del comune
     * @param municipality nome del comune
     * @param address indirizzo
     * @param taxCode codice fiscale, salvato in maiuscolo
     * @param contactPerson referente
     * @param type tipologia
     */
    public Organization(
            String name,
            String municipalityCode,
            String municipality,
            String address,
            String taxCode,
            String contactPerson,
            OrganizationKind type) {
        this(UUID.randomUUID(), name, municipalityCode, municipality, address, taxCode, contactPerson, type);
    }

    /**
     * Crea un'organizzazione con un identificativo dato, per i dati demo che altri moduli
     * referenziano per UUID.
     *
     * @param id identificativo
     * @param name ragione sociale
     * @param municipalityCode codice ISTAT del comune
     * @param municipality nome del comune
     * @param address indirizzo
     * @param taxCode codice fiscale, salvato in maiuscolo
     * @param contactPerson referente
     * @param type tipologia
     */
    public Organization(
            UUID id,
            String name,
            String municipalityCode,
            String municipality,
            String address,
            String taxCode,
            String contactPerson,
            OrganizationKind type) {
        this.id = Objects.requireNonNull(id, "Identificativo obbligatorio");
        this.type = Objects.requireNonNull(type, "Tipologia obbligatoria");
        apply(name, municipalityCode, municipality, address, taxCode, contactPerson);
    }

    /**
     * Aggiorna l'anagrafica e registra chi l'ha modificata e quando (QS-02).
     *
     * @param name ragione sociale
     * @param municipalityCode codice ISTAT del comune
     * @param municipality nome del comune
     * @param address indirizzo
     * @param taxCode codice fiscale, salvato in maiuscolo
     * @param contactPerson referente
     * @param actor username di chi modifica
     * @param at istante della modifica
     */
    public void update(
            String name,
            String municipalityCode,
            String municipality,
            String address,
            String taxCode,
            String contactPerson,
            String actor,
            Instant at) {
        String author = requiredText(actor, "Autore della modifica");
        Instant when = Objects.requireNonNull(at, "Data della modifica obbligatoria");
        apply(name, municipalityCode, municipality, address, taxCode, contactPerson);
        this.updatedBy = author;
        this.updatedAt = when;
    }

    private void apply(String name, String municipalityCode, String municipality, String address, String taxCode,
            String contactPerson) {
        String checkedName = requiredText(name, "Ragione sociale");
        String checkedMunicipalityCode = requiredText(municipalityCode, "Codice ISTAT del comune");
        String checkedMunicipality = requiredText(municipality, "Comune");
        String checkedAddress = requiredText(address, "Indirizzo");
        String checkedTaxCode = requiredText(taxCode, "Codice fiscale").toUpperCase(Locale.ROOT);
        String checkedContact = requiredText(contactPerson, "Referente");
        this.name = checkedName;
        this.municipalityCode = checkedMunicipalityCode;
        this.municipality = checkedMunicipality;
        this.address = checkedAddress;
        this.taxCode = checkedTaxCode;
        this.contactPerson = checkedContact;
    }

    private static String requiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " obbligatorio.");
        }
        return value.trim();
    }
}
