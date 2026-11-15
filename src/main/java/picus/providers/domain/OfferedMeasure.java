package picus.providers.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Misura erogata da un'Organizzazione Partner Territoriale (OPT) con relativa capacità (US-05).
 *
 * <p>Un'OPT erogatrice dichiara quali misure può erogare e con quali fasce di disponibilità settimanali.
 * La presenza di almeno una fascia è obbligatoria per legge di dominio (AC 2).
 */
@Entity
@Table(
    name = "offered_measures",
    uniqueConstraints = @UniqueConstraint(name = "uk_offered_measure_org_measure", columnNames = {"organization_id", "measure_id"})
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OfferedMeasure {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "measure_id", nullable = false)
    private UUID measureId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "offered_measure_slots", joinColumns = @JoinColumn(name = "offered_measure_id"))
    private Set<WeeklySlot> availabilitySlots = new HashSet<>();

    /**
     * Costruisce una dichiarazione di misura erogata.
     *
     * @param organizationId identificativo dell'OPT erogatrice
     * @param measureId identificativo della misura di sostegno a catalogo
     * @param availabilitySlots insieme di slot settimanali (obbligatorio, non vuoto)
     */
    public OfferedMeasure(UUID organizationId, UUID measureId, Set<WeeklySlot> availabilitySlots) {
        if (organizationId == null) {
            throw new IllegalArgumentException("L'identificativo dell'organizzazione è obbligatorio");
        }
        if (measureId == null) {
            throw new IllegalArgumentException("L'identificativo della misura è obbligatorio");
        }
        validateSlots(availabilitySlots);
        this.organizationId = organizationId;
        this.measureId = measureId;
        this.availabilitySlots = new HashSet<>(availabilitySlots);
    }

    /**
     * Costruisce una dichiarazione con identificativo prefissato.
     *
     * @param id identificativo dell'entità
     * @param organizationId identificativo dell'OPT erogatrice
     * @param measureId identificativo della misura
     * @param availabilitySlots insieme di slot settimanali (obbligatorio, non vuoto)
     */
    public OfferedMeasure(UUID id, UUID organizationId, UUID measureId, Set<WeeklySlot> availabilitySlots) {
        this(organizationId, measureId, availabilitySlots);
        this.id = id;
    }

    /**
     * Aggiorna le fasce orarie settimanali di disponibilità (capacità di erogazione).
     *
     * @param newSlots nuove fasce orarie (obbligatorio, non vuoto)
     */
    public void updateSlots(Set<WeeklySlot> newSlots) {
        validateSlots(newSlots);
        this.availabilitySlots.clear();
        this.availabilitySlots.addAll(newSlots);
    }

    /**
     * Restituisce una vista non modificabile degli slot di disponibilità.
     *
     * @return insieme non modificabile degli slot settimanali
     */
    public Set<WeeklySlot> getAvailabilitySlots() {
        return Collections.unmodifiableSet(availabilitySlots);
    }

    private void validateSlots(Set<WeeklySlot> slots) {
        if (slots == null || slots.isEmpty()) {
            throw new IllegalArgumentException("La capacità di erogazione è obbligatoria: selezionare almeno uno slot");
        }
    }
}
