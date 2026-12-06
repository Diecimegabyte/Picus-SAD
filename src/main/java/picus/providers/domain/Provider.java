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

/**
 * Offerta di un soggetto erogatore; non contiene credenziali né dati degli assistiti.
 *
 * <p>Il candidato con account risponde alla proposta dal proprio account: l'OPT erogatrice tramite
 * {@code organizationId}, l'Operatore pagato dal Banco tramite {@code accountUserId}. Il Centro PICUS non ha
 * account e per lui risponde il Banco.
 */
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
    /** Altri comuni coperti oltre al comune principale, come codici ISTAT (US-06). */
    @ElementCollection
    @CollectionTable(name = "provider_municipalities", joinColumns = @JoinColumn(name = "provider_id"),
        uniqueConstraints = @UniqueConstraint(columnNames = {"provider_id", "municipality_code"}))
    @Column(name = "municipality_code", nullable = false, length = 6)
    private Set<String> coveredMunicipalityCodes = new HashSet<>();
    /** OPT che risponde per l'erogatore: l'OPT erogatrice stessa o l'OPT di appartenenza del tipo 3. */
    private UUID organizationId;
    /** Utente che risponde per l'erogatore; solo per gli Operatori pagati dal Banco. */
    private UUID accountUserId;

    public Provider(UUID id, String displayName, ProviderKind kind, String municipality, Set<UUID> measureIds) {
        this(id, displayName, kind, municipality, measureIds, null, null);
    }

    public Provider(UUID id, String displayName, ProviderKind kind, String municipality, Set<UUID> measureIds,
                    UUID organizationId, UUID accountUserId) {
        this.id = Objects.requireNonNull(id, "Identificativo obbligatorio");
        this.displayName = requiredText(displayName);
        this.kind = Objects.requireNonNull(kind, "Tipologia obbligatoria");
        this.municipality = requiredText(municipality);
        this.offeredMeasureIds = new HashSet<>(Set.copyOf(measureIds));
        if (kind == ProviderKind.OPERATORE_OPT && organizationId == null) {
            throw new IllegalArgumentException("Un operatore messo a disposizione da un'OPT richiede l'OPT di appartenenza.");
        }
        if (organizationId != null && kind != ProviderKind.OPT_EROGATRICE && kind != ProviderKind.OPERATORE_OPT) {
            throw new IllegalArgumentException("Solo un'OPT erogatrice o un operatore di un'OPT ha un'organizzazione che risponde.");
        }
        if (accountUserId != null && kind != ProviderKind.OPERATORE_PAGATO_DAL_BANCO) {
            throw new IllegalArgumentException("Solo un Operatore pagato dal Banco ha un account che risponde.");
        }
        this.organizationId = organizationId;
        this.accountUserId = accountUserId;
    }

    /** Aggiorna i dati modificabili dal profilo (US-06): nome, comune, comuni coperti e misure. */
    public void updateCoverage(String displayName, String municipality, Set<String> coveredMunicipalityCodes,
                               Set<UUID> measureIds) {
        String name = requiredText(displayName);
        String operativeMunicipality = requiredText(municipality);
        Objects.requireNonNull(coveredMunicipalityCodes, "Comuni coperti obbligatori");
        Objects.requireNonNull(measureIds, "Misure obbligatorie");
        for (String code : coveredMunicipalityCodes) {
            if (code == null || !code.matches("\\d{6}")) {
                throw new IllegalArgumentException("Codice ISTAT non valido: " + code);
            }
        }
        this.displayName = name;
        this.municipality = operativeMunicipality;
        this.coveredMunicipalityCodes = new HashSet<>(Set.copyOf(coveredMunicipalityCodes));
        this.offeredMeasureIds = new HashSet<>(Set.copyOf(measureIds));
    }

    public Set<UUID> getOfferedMeasureIds() { return Set.copyOf(offeredMeasureIds); }

    public Set<String> getCoveredMunicipalityCodes() { return Set.copyOf(coveredMunicipalityCodes); }


    public void anonymizeDisplayName() {
        this.displayName = "Account anonimizzato";
    }

    private static String requiredText(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Nome e comune operativo sono obbligatori.");
        }
        return value.trim();
    }
}
