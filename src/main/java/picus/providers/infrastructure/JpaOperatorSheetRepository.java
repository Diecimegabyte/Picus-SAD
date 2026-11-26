package picus.providers.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import picus.providers.domain.OperatorSheet;
import picus.providers.domain.OperatorSheetRepository;

/** Adattatore JPA per le schede operatore; i metodi base e la ricerca per account sono derivati dal nome. */
public interface JpaOperatorSheetRepository extends JpaRepository<OperatorSheet, UUID>, OperatorSheetRepository {
}
