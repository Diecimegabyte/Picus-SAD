package picus.providers.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Offerta di un soggetto erogatore; non contiene credenziali né dati degli assistiti. */
@Entity
@Table(name = "providers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Provider {
    @Id private UUID id;
    @Column(nullable = false) private String displayName;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) private ProviderKind kind;
    @Column(nullable = false) private String municipality;
    @ElementCollection
    @CollectionTable(name = "provider_measures", joinColumns = @JoinColumn(name = "provider_id"),
        uniqueConstraints = @UniqueConstraint(columnNames = {"provider_id", "measure_id"}))
    @Column(name = "measure_id", nullable = false)
    private Set<UUID> offeredMeasureIds = new HashSet<>();

    public Provider(UUID id, String displayName, ProviderKind kind, String municipality, Set<UUID> measureIds) {
        this.id = Objects.requireNonNull(id, "Identificativo obbligatorio");
        this.displayName = requiredText(displayName);
        this.kind = Objects.requireNonNull(kind, "Tipologia obbligatoria");
        this.municipality = requiredText(municipality);
        this.offeredMeasureIds = new HashSet<>(Set.copyOf(measureIds));
    }

    public Set<UUID> getOfferedMeasureIds() { return Set.copyOf(offeredMeasureIds); }

    private static String requiredText(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Nome e comune operativo sono obbligatori.");
        }
        return value.trim();
    }
}
