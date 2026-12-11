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
 * codice fiscale e referente, oltre ai contatti aggiornabili su proposta dell'OPT (US-34).
 * Ogni modifica registra autore e data (QS-02).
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

    @Column(length = 255)
    private String contacts;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private OrganizationKind type;

    @Column(length = 100)
    private String category;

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
        this(UUID.randomUUID(), name, municipalityCode, municipality, address, taxCode, contactPerson, type, null);
    }

    public Organization(
            String name,
            String municipalityCode,
            String municipality,
            String address,
            String taxCode,
            String contactPerson,
            OrganizationKind type,
            String category) {
        this(UUID.randomUUID(), name, municipalityCode, municipality, address, taxCode, contactPerson, type, category);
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
        this(id, name, municipalityCode, municipality, address, taxCode, contactPerson, type, null);
    }

    /**
     * Crea un'organizzazione con un identificativo dato e categoria.
     *
     * @param id identificativo
     * @param name ragione sociale
     * @param municipalityCode codice ISTAT del comune
     * @param municipality comune
     * @param address indirizzo
     * @param taxCode codice fiscale, salvato in maiuscolo
     * @param contactPerson referente
     * @param type tipologia
     * @param category tipologia/categoria specifica (es. Parrocchia, Comune, Protezione Civile)
     */
    public Organization(
            UUID id,
            String name,
            String municipalityCode,
            String municipality,
            String address,
            String taxCode,
            String contactPerson,
            OrganizationKind type,
            String category) {
        this.id = Objects.requireNonNull(id, "Identificativo obbligatorio");
        this.type = Objects.requireNonNull(type, "Tipologia obbligatoria");
        this.category = category;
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

    /**
     * Aggiorna anagrafica e tipologia registrando autore e data solo se almeno un campo è cambiato.
     *
     * @return {@code true} se l'anagrafica è stata effettivamente modificata
     */
    public boolean updateDetails(
            String name,
            String municipalityCode,
            String municipality,
            String address,
            String taxCode,
            String contactPerson,
            String category,
            String actor,
            Instant at) {
        String author = requiredText(actor, "Autore della modifica");
        Instant when = Objects.requireNonNull(at, "Data della modifica obbligatoria");
        String prevName = this.name;
        String prevMunicipalityCode = this.municipalityCode;
        String prevMunicipality = this.municipality;
        String prevAddress = this.address;
        String prevTaxCode = this.taxCode;
        String prevContact = this.contactPerson;
        String prevCategory = this.category;
        apply(name, municipalityCode, municipality, address, taxCode, contactPerson);
        changeCategory(category);
        boolean changed = !Objects.equals(prevName, this.name)
                || !Objects.equals(prevMunicipalityCode, this.municipalityCode)
                || !Objects.equals(prevMunicipality, this.municipality)
                || !Objects.equals(prevAddress, this.address)
                || !Objects.equals(prevTaxCode, this.taxCode)
                || !Objects.equals(prevContact, this.contactPerson)
                || !Objects.equals(prevCategory, this.category);
        if (changed) {
            this.updatedBy = author;
            this.updatedAt = when;
        }
        return changed;
    }

    /**
     * Aggiorna anagrafica, contatti e tipologia registrando autore e data solo se almeno un campo è cambiato.
     *
     * @return {@code true} se l'anagrafica è stata effettivamente modificata
     */
    public boolean updateDetails(
            String name,
            String municipalityCode,
            String municipality,
            String address,
            String taxCode,
            String contactPerson,
            String contacts,
            String category,
            String actor,
            Instant at) {
        String prevContacts = this.contacts;
        String nextContacts = normalizeOptionalText(contacts, 255, "Contatti");
        boolean baseChanged = updateDetails(
                name, municipalityCode, municipality, address, taxCode, contactPerson, category, actor, at);
        if (!Objects.equals(prevContacts, nextContacts)) {
            this.contacts = nextContacts;
            this.updatedBy = requiredText(actor, "Autore della modifica");
            this.updatedAt = Objects.requireNonNull(at, "Data della modifica obbligatoria");
            return true;
        }
        return baseChanged;
    }

    /**
     * Aggiorna tutti i campi self-service dell'OPT (indirizzo, referente, contatti).
     *
     * @return {@code true} se almeno un campo è effettivamente cambiato
     */
    public boolean updateSelfServiceDetails(
            String address,
            String contactPerson,
            String contacts,
            String actor,
            Instant at) {
        return applyApprovedProposal(address, contactPerson, true, contacts, actor, at);
    }

    /**
     * Applica in modo selettivo i soli campi modificati da una proposta approvata (US-34),
     * lasciando intatti i campi non toccati dalla proposta.
     *
     * @param newAddressIfChanged nuovo indirizzo, oppure {@code null} se non modificato dalla proposta
     * @param newContactPersonIfChanged nuovo referente, oppure {@code null} se non modificato dalla proposta
     * @param updateContacts {@code true} se la proposta modifica i contatti
     * @param newContacts nuovi contatti (può essere {@code null} se rimossi o assenti)
     * @param actor revisore che approva
     * @param at istante di approvazione
     * @return {@code true} se almeno un campo è stato effettivamente aggiornato
     */
    public boolean applyApprovedProposal(
            String newAddressIfChanged,
            String newContactPersonIfChanged,
            boolean updateContacts,
            String newContacts,
            String actor,
            Instant at) {
        String author = requiredText(actor, "Autore della modifica");
        Instant when = Objects.requireNonNull(at, "Data della modifica obbligatoria");

        boolean changed = false;
        if (newAddressIfChanged != null) {
            String checkedAddress = requiredText(newAddressIfChanged, "Indirizzo");
            if (!Objects.equals(this.address, checkedAddress)) {
                this.address = checkedAddress;
                changed = true;
            }
        }
        if (newContactPersonIfChanged != null) {
            String checkedContact = requiredText(newContactPersonIfChanged, "Referente");
            if (!Objects.equals(this.contactPerson, checkedContact)) {
                this.contactPerson = checkedContact;
                changed = true;
            }
        }
        if (updateContacts) {
            String checkedContacts = normalizeOptionalText(newContacts, 255, "Contatti");
            if (!Objects.equals(this.contacts, checkedContacts)) {
                this.contacts = checkedContacts;
                changed = true;
            }
        }
        if (changed) {
            this.updatedBy = author;
            this.updatedAt = when;
        }
        return changed;
    }

    /**
     * Imposta la tipologia dell'OPT usata per comporre i gruppi di destinatari (US-24, AC 2).
     *
     * @param category tipologia (es. Parrocchia, Comune, Protezione Civile); vuota o {@code null} la toglie
     */
    public void changeCategory(String category) {
        String trimmed = category == null ? null : category.trim();
        if (trimmed != null && trimmed.length() > 100) {
            throw new IllegalArgumentException("Tipologia troppo lunga (massimo 100 caratteri)");
        }
        this.category = trimmed == null || trimmed.isEmpty() ? null : trimmed;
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

    private static String normalizeOptionalText(String value, int maxLength, String fieldName) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " troppo lungo (massimo " + maxLength + " caratteri)");
        }
        return trimmed;
    }
}