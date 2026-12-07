package picus.reporting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Conteggio aggregato di una singola cella (misura × categoria) nei dati di Sezione 1 (US-21, QS-03).
 * Registra un intero non negativo: in bozza può essere {@code 0} per distinguere uno zero esplicito da una cella
 * lasciata vuota alla riapertura del form, mentre alla consegna definitiva restano solo i conteggi positivi ({@code >= 1}).
 * Nessun dato personale degli assistiti è ammesso.
 */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SectionOneEntry {

    /** Limite massimo ragionevole per singolo conteggio trimestrale. */
    public static final int MAX_COUNT = 1_000_000;

    @Column(name = "measure_id", nullable = false)
    private UUID measureId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 40)
    private RecipientCategory category;

    @Column(name = "people_count", nullable = false)
    private int peopleCount;

    /**
     * Crea una voce aggregata per la coppia misura/categoria.
     *
     * @param measureId identificativo della misura
     * @param category categoria della Sezione 1
     * @param peopleCount numero di persone (o di nuclei familiari per il gruppo {@link RecipientCategory.Group#NUCLEI}), tra 0 e {@value #MAX_COUNT}
     */
    public SectionOneEntry(UUID measureId, RecipientCategory category, int peopleCount) {
        this.measureId = Objects.requireNonNull(measureId, "La misura è obbligatoria");
        this.category = Objects.requireNonNull(category, "La categoria è obbligatoria");
        if (peopleCount < 0 || peopleCount > MAX_COUNT) {
            throw new IllegalArgumentException(
                    "Il conteggio deve essere compreso tra 0 e " + MAX_COUNT + ".");
        }
        this.peopleCount = peopleCount;
    }
}
