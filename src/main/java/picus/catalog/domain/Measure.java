package picus.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Misura di sostegno presente nel catalogo (US-04).
 *
 * <p>Rappresenta una misura standardizzata attivabile per le richieste di servizio o erogabile dalle OPT.
 * Il Banco la gestisce senza sviluppatori (QS-08): non si cancella, si disattiva, così le richieste e le
 * offerte che la citano continuano a risolverne il nome. Data e autore dell'ultima modifica danno una
 * tracciabilità leggera, senza storico (ipotesi di US-04).
 */
@Entity
@Table(name = "catalog_measures", uniqueConstraints = @UniqueConstraint(columnNames = "name"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Measure {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    /**
     * Nome in minuscolo: chiave di unicità senza distinzione di maiuscole. Il nome mostrato non cambia.
     * Lunga il doppio del nome perché {@code toLowerCase} può allungare il testo (per esempio «İ» diventa
     * «i» più un accento combinante): in {@code Locale.ROOT} un carattere produce al massimo due caratteri.
     */
    @Column(nullable = false, unique = true, length = 300)
    private String normalizedName;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, length = 80)
    private String typology;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private Instant lastModifiedAt;

    @Column(nullable = false, length = 100)
    private String lastModifiedBy;

    /**
     * Costruisce una misura con identificativo generato automaticamente.
     *
     * @param name nome della misura
     * @param description descrizione estesa della misura
     * @param active {@code true} se la misura è attiva e selezionabile
     */
    public Measure(String name, String description, boolean active) {
        this(name, description, STANDARD_TYPOLOGY, active, SYSTEM_ACTOR);
    }

    /**
     * Costruisce una misura indicando tipologia e autore dell'inserimento.
     *
     * @param name nome della misura
     * @param description descrizione estesa della misura
     * @param typology tipologia della misura (per esempio «Ministeriale»)
     * @param active {@code true} se la misura è attiva e selezionabile
     * @param createdBy nome utente di chi inserisce la misura
     */
    public Measure(String name, String description, String typology, boolean active, String createdBy) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Il nome della misura è obbligatorio");
        }
        this.name = name.trim();
        this.normalizedName = this.name.toLowerCase(Locale.ROOT);
        this.description = description;
        this.typology = requireText(typology, "La tipologia della misura è obbligatoria");
        this.active = active;
        markModified(createdBy);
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

    /** Tipologia delle misure precaricate dal Ministero. */
    public static final String STANDARD_TYPOLOGY = "Ministeriale";

    /** Autore registrato per i dati caricati dal sistema. */
    public static final String SYSTEM_ACTOR = "sistema";

    /**
     * Aggiorna descrizione e tipologia. Il nome non cambia: identifica la misura per gli utenti.
     *
     * @param description nuova descrizione
     * @param typology nuova tipologia
     * @param modifiedBy nome utente di chi modifica
     */
    public void updateDetails(String description, String typology, String modifiedBy) {
        this.description = description;
        this.typology = requireText(typology, "La tipologia della misura è obbligatoria");
        markModified(modifiedBy);
    }

    /**
     * Rende la misura non più selezionabile nelle nuove richieste e offerte.
     *
     * @param modifiedBy nome utente di chi disattiva
     */
    public void deactivate(String modifiedBy) {
        this.active = false;
        markModified(modifiedBy);
    }

    /**
     * Riattiva una misura disattivata, che torna selezionabile nelle nuove richieste e offerte.
     *
     * @param modifiedBy nome utente di chi riattiva
     */
    public void reactivate(String modifiedBy) {
        this.active = true;
        markModified(modifiedBy);
    }

    private void markModified(String modifiedBy) {
        this.lastModifiedBy = requireText(modifiedBy, "L'autore della modifica è obbligatorio");
        this.lastModifiedAt = Instant.now();
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
