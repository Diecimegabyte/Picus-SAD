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
 * Registra soltanto un numero intero positivo; nessun dato personale degli assistiti è ammesso.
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
     * Crea una voce aggregata positiva per la coppia misura/categoria.
     *
     * @param measureId identificativo della misura
     * @param category categoria della Sezione 1
     * @param peopleCount numero di persone (o di nuclei familiari per il gruppo {@link RecipientCategory.Group#NUCLEI}), tra 1 e {@value #MAX_COUNT}
     */
    public SectionOneEntry(UUID measureId, RecipientCategory category, int peopleCount) {
        this.measureId = Objects.requireNonNull(measureId, "La misura è obbligatoria");
        this.category = Objects.requireNonNull(category, "La categoria è obbligatoria");
        if (peopleCount < 1 || peopleCount > MAX_COUNT) {
            throw new IllegalArgumentException(
                    "Il conteggio deve essere compreso tra 1 e " + MAX_COUNT + ".");
        }
        this.peopleCount = peopleCount;
    }
}
