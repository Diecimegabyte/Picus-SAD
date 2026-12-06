package picus.reporting.application;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Riga di una scheda operatore inviata nel riepilogo trimestrale (US-17). Solo nome e cognome dell'operatore:
 * nessun codice fiscale, data o luogo di nascita (US-16, QS-04).
 *
 * @param lastName cognome dell'operatore
 * @param firstName nome dell'operatore
 * @param operatorTypeLabel etichetta della tipologia di operatore
 * @param contractType tipologia contrattuale
 * @param contractLevel area o livello contrattuale
 * @param hourlyGrossCost costo orario lordo
 * @param hoursWorked ore prestate nel trimestre
 * @param estimatedCost costo lordo stimato (costo orario × ore), {@code null} se non calcolabile
 * @param assistedHouseholds nuclei familiari assistiti
 * @param totalBeneficiaries totale dei destinatari finali
 * @param directAccesses persone con accesso diretto senza richiesta PICUS
 * @param countsByCategory conteggi per {@code RecipientCategory.name()}, in ordine di enum (0 se assente)
 */
public record OperatorSummaryRowView(
        String lastName,
        String firstName,
        String operatorTypeLabel,
        String contractType,
        String contractLevel,
        BigDecimal hourlyGrossCost,
        BigDecimal hoursWorked,
        BigDecimal estimatedCost,
        int assistedHouseholds,
        int totalBeneficiaries,
        int directAccesses,
        Map<String, Integer> countsByCategory) {
}
