package picus.communications.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Gruppo di destinatari gestito dal Banco per l'invio delle comunicazioni (US-24, ADR-007).
 *
 * <p>I gruppi possono essere destinati a OPT o a Operatori pagati dal Banco (AC 1),
 * e possono essere composti per tipologia (con un filtro categoriale) oppure a mano (con un insieme
 * esplicito di identificativi di destinatari) (AC 2).
 *
 * <p>Adotta il lock ottimistico ({@link Version}) per proteggere da modifiche concorrenti.
 */
@Entity
@Table(name = "recipient_groups")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecipientGroup {

    @Id
    private UUID id;

    @Version
    private Long version;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RecipientGroupTarget targetType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CompositionMethod compositionType;

    @Column(length = 100)
    private String filterTypology;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "recipient_group_members", joinColumns = @JoinColumn(name = "group_id"))
    @Column(name = "recipient_id")
    private Set<UUID> memberIds = new HashSet<>();

    @Column(length = 100)
    private String createdBy;

    private Instant createdAt;

    @Column(length = 100)
    private String updatedBy;

    private Instant updatedAt;

    /**
     * Crea un nuovo gruppo di destinatari con identificativo generato automaticamente.
     */
    public RecipientGroup(
            String name,
            String description,
            RecipientGroupTarget targetType,
            CompositionMethod compositionType,
            String filterTypology,
            Set<UUID> memberIds,
            String createdBy,
            Instant createdAt) {
        this(UUID.randomUUID(), name, description, targetType, compositionType, filterTypology, memberIds, createdBy, createdAt);
    }

    /**
     * Crea un gruppo con un identificativo dato.
     */
    public RecipientGroup(
            UUID id,
            String name,
            String description,
            RecipientGroupTarget targetType,
            CompositionMethod compositionType,
            String filterTypology,
            Set<UUID> memberIds,
            String createdBy,
            Instant createdAt) {
        this.id = Objects.requireNonNull(id, "Identificativo gruppo obbligatorio");
        this.createdBy = createdBy;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        apply(name, description, targetType, compositionType, filterTypology, memberIds);
    }

    /**
     * Aggiorna le proprietà del gruppo.
     */
    public void update(
            String name,
            String description,
            RecipientGroupTarget targetType,
            CompositionMethod compositionType,
            String filterTypology,
            Set<UUID> memberIds,
            String updatedBy,
            Instant updatedAt) {
        apply(name, description, targetType, compositionType, filterTypology, memberIds);
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt != null ? updatedAt : Instant.now();
    }

    private void apply(
            String name,
            String description,
            RecipientGroupTarget targetType,
            CompositionMethod compositionType,
            String filterTypology,
            Set<UUID> memberIds) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Il nome del gruppo è obbligatorio");
        }
        if (name.length() > 150) {
            throw new IllegalArgumentException("Il nome del gruppo non può superare 150 caratteri");
        }
        this.name = name.trim();
        this.description = description != null ? description.trim() : null;
        this.targetType = Objects.requireNonNull(targetType, "La tipologia destinatari è obbligatoria");
        this.compositionType = Objects.requireNonNull(compositionType, "La modalità di composizione è obbligatoria");

        if (this.compositionType == CompositionMethod.TIPOLOGIA) {
            if (filterTypology == null || filterTypology.isBlank()) {
                throw new IllegalArgumentException("La tipologia per il filtro è obbligatoria per i gruppi per tipologia");
            }
            this.filterTypology = filterTypology.trim();
            this.memberIds.clear();
        } else {
            this.filterTypology = null;
            this.memberIds.clear();
            if (memberIds != null) {
                this.memberIds.addAll(memberIds);
            }
        }
    }

    public Set<UUID> getMemberIds() {
        return Collections.unmodifiableSet(memberIds);
    }

    public boolean isManual() {
        return compositionType == CompositionMethod.MANUALE;
    }

    public boolean isByTypology() {
        return compositionType == CompositionMethod.TIPOLOGIA;
    }

    public boolean hasMember(UUID recipientId) {
        return recipientId != null && memberIds.contains(recipientId);
    }

    public void addMember(UUID recipientId) {
        if (recipientId != null) {
            this.memberIds.add(recipientId);
        }
    }

    public void removeMember(UUID recipientId) {
        if (recipientId != null) {
            this.memberIds.remove(recipientId);
        }
    }
}
