package picus.reporting.application;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Totali delle schede operatori inviate nel trimestre (US-17). I valori nulli per ore e costo sono esclusi dalla somma.
 *
 * @param sheetCount numero di schede inviate
 * @param hoursWorked somma delle ore prestate
 * @param estimatedCost somma dei costi lordi stimati
 * @param assistedHouseholds somma dei nuclei familiari assistiti
 * @param totalBeneficiaries somma dei destinatari finali
 * @param directAccesses somma degli accessi diretti senza richiesta PICUS
 * @param totalsByCategory somma per {@code RecipientCategory.name()} su tutte le schede inviate, in ordine di enum
 */
public record OperatorSummaryTotalsView(
        int sheetCount,
        BigDecimal hoursWorked,
        BigDecimal estimatedCost,
        int assistedHouseholds,
        int totalBeneficiaries,
        int directAccesses,
        Map<String, Long> totalsByCategory) {
}
