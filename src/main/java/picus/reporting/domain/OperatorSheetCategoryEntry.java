package picus.reporting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Conteggio aggregato per una categoria di destinatari nella scheda trimestrale dell'operatore
 * (US-15 AC 1 e AC 2, QS-03). Nessun dato identificativo degli assistiti è registrato.
 */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OperatorSheetCategoryEntry {

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 40)
    private RecipientCategory category;

    @Column(name = "people_count", nullable = false)
    private int peopleCount;

    /**
     * Crea una voce aggregata positiva per la categoria indicata.
     *
     * @param category categoria dei destinatari
     * @param peopleCount numero di persone (o di nuclei familiari per il gruppo {@link RecipientCategory.Group#NUCLEI}), tra 1 e {@value SectionOneEntry#MAX_COUNT}
     */
    public OperatorSheetCategoryEntry(RecipientCategory category, int peopleCount) {
        this.category = Objects.requireNonNull(category, "La categoria è obbligatoria");
        if (peopleCount < 1 || peopleCount > SectionOneEntry.MAX_COUNT) {
            throw new IllegalArgumentException(
                    "Il conteggio deve essere compreso tra 1 e " + SectionOneEntry.MAX_COUNT + ".");
        }
        this.peopleCount = peopleCount;
    }
}
