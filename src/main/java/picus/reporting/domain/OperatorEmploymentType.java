package picus.reporting.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Tipologia di operatore pagato dal Banco prevista nella scheda trimestrale (US-15 AC 1, OQ-06).
 * Volontari e personale delle OPT non compilano la scheda (US-15 AC 5).
 */
@Getter
@RequiredArgsConstructor
public enum OperatorEmploymentType {

    INTERNO("Operatore interno pagato dal Banco"),
    ESTERNO_TERRITORIO("Operatore esterno sul territorio pagato dal Banco");

    private final String label;
}
