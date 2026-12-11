package picus.organizations.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Proposta di modifica dei campi modificabili dall'OPT (indirizzo, referente, contatti)
 * soggetta ad approvazione del Banco o dell'Amministratore Account (US-34).
 */
@Entity
@Table(name = "organization_change_proposals")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrganizationChangeProposal {

    @Id
    private UUID id;

    @Version
    private Long version;

    @Column(nullable = false)
    private UUID organizationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProposalStatus status;

    @Column(nullable = false)
    private String previousAddress;

    @Column(nullable = false)
    private String previousContactPerson;

    @Column(length = 255)
    private String previousContacts;

    @Column(nullable = false)
    private String proposedAddress;

    @Column(nullable = false)
    private String proposedContactPerson;

    @Column(length = 255)
    private String proposedContacts;

    @Column(nullable = false, length = 100)
    private String requestedBy;

    @Column(nullable = false)
    private UUID requestedByAccountId;

    @Column(nullable = false)
    private Instant requestedAt;

    @Column(length = 100)
    private String reviewedBy;

    private Instant reviewedAt;

    @Column(length = 500)
    private String rejectionReason;

    private OrganizationChangeProposal(
            UUID organizationId,
            String previousAddress,
            String previousContactPerson,
            String previousContacts,
            String proposedAddress,
            String proposedContactPerson,
            String proposedContacts,
            String requestedBy,
            UUID requestedByAccountId,
            Instant requestedAt) {
        this.id = UUID.randomUUID();
        this.organizationId = Objects.requireNonNull(organizationId, "Organizzazione obbligatoria");
        this.status = ProposalStatus.IN_ATTESA;
        this.previousAddress = requiredText(previousAddress, "Indirizzo attuale", 255);
        this.previousContactPerson = requiredText(previousContactPerson, "Referente attuale", 255);
        this.previousContacts = normalizeOptionalText(previousContacts, 255, "Contatti attuali");
        this.proposedAddress = requiredText(proposedAddress, "Nuovo indirizzo", 255);
        this.proposedContactPerson = requiredText(proposedContactPerson, "Nuovo referente", 255);
        this.proposedContacts = normalizeOptionalText(proposedContacts, 255, "Nuovi contatti");
        this.requestedBy = requiredText(requestedBy, "Autore proposta", 100);
        this.requestedByAccountId = Objects.requireNonNull(requestedByAccountId, "Account richiedente obbligatorio");
        this.requestedAt = Objects.requireNonNull(requestedAt, "Data richiesta obbligatoria");

        if (!hasChanges()) {
            throw new IllegalArgumentException("Nessuna modifica rilevata rispetto ai dati attuali.");
        }
    }

    public static OrganizationChangeProposal create(
            Organization organization,
            String proposedAddress,
            String proposedContactPerson,
            String proposedContacts,
            String requestedBy,
            UUID requestedByAccountId,
            Instant requestedAt) {
        Objects.requireNonNull(organization, "Organizzazione obbligatoria");
        if (organization.getType() != OrganizationKind.OPT) {
            throw new IllegalArgumentException("Solo le OPT possono proporre modifiche anagrafiche.");
        }
        return new OrganizationChangeProposal(
                organization.getId(),
                organization.getAddress(),
                organization.getContactPerson(),
                organization.getContacts(),
                proposedAddress,
                proposedContactPerson,
                proposedContacts,
                requestedBy,
                requestedByAccountId,
                requestedAt);
    }

    public boolean isAddressChanged() {
        return !Objects.equals(previousAddress, proposedAddress);
    }

    public boolean isContactPersonChanged() {
        return !Objects.equals(previousContactPerson, proposedContactPerson);
    }

    public boolean isContactsChanged() {
        return !Objects.equals(previousContacts, proposedContacts);
    }

    public boolean hasChanges() {
        return isAddressChanged() || isContactPersonChanged() || isContactsChanged();
    }

    /** Elenco sintetico dei campi modificati, utile per UI e audit (QS-02). */
    public List<String> changedFieldNames() {
        List<String> fields = new ArrayList<>();
        if (isAddressChanged()) {
            fields.add("indirizzo");
        }
        if (isContactPersonChanged()) {
            fields.add("referente");
        }
        if (isContactsChanged()) {
            fields.add("contatti");
        }
        return List.copyOf(fields);
    }

    public void approve(String reviewer, Instant at) {
        ensurePending();
        this.reviewedBy = requiredText(reviewer, "Revisore", 100);
        this.reviewedAt = Objects.requireNonNull(at, "Data approvazione obbligatoria");
        this.status = ProposalStatus.APPROVATA;
    }

    public void reject(String reviewer, Instant at, String reason) {
        ensurePending();
        String checkedReason = requiredText(reason, "Motivo del rifiuto", 500);
        this.reviewedBy = requiredText(reviewer, "Revisore", 100);
        this.reviewedAt = Objects.requireNonNull(at, "Data rifiuto obbligatoria");
        this.rejectionReason = checkedReason;
        this.status = ProposalStatus.RIFIUTATA;
    }

    /** Anonimizza lo username del richiedente per esercizio diritti GDPR (#175). */
    public void anonymizeRequester() {
        this.requestedBy = "account-anonimizzato";
    }

    private void ensurePending() {
        if (this.status != ProposalStatus.IN_ATTESA) {
            throw new IllegalStateException("La proposta non è più in attesa di valutazione.");
        }
    }

    private static String requiredText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " obbligatorio.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " troppo lungo (massimo " + maxLength + " caratteri).");
        }
        return trimmed;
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
            throw new IllegalArgumentException(fieldName + " troppo lungo (massimo " + maxLength + " caratteri).");
        }
        return trimmed;
    }
}