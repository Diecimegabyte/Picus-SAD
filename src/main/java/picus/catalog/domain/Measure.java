package picus.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Misura di sostegno presente nel catalogo (US-04).
 *
 * <p>Rappresenta una misura standardizzata attivabile per le richieste di servizio o erogabile dalle OPT.
 */
@Entity
@Table(name = "catalog_measures")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Measure {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private boolean active;

    /**
     * Costruisce una misura con identificativo generato automaticamente.
     *
     * @param name nome della misura
     * @param description descrizione estesa della misura
     * @param active {@code true} se la misura è attiva e selezionabile
     */
    public Measure(String name, String description, boolean active) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Il nome della misura è obbligatorio");
        }
        this.name = name.trim();
        this.description = description;
        this.active = active;
    }

    /**
     * Costruisce una misura con identificativo prefissato (utile per test o precaricamento).
     *
     * @param id identificativo della misura
     * @param name nome della misura
     * @param description descrizione estesa della misura
     * @param active {@code true} se la misura è attiva e selezionabile
     */
    public Measure(UUID id, String name, String description, boolean active) {
        this(name, description, active);
        this.id = id;
    }
}
