package picus.reporting.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Riga di una scheda operatore inviata nel riepilogo trimestrale (US-17). Codice fiscale, data e luogo di nascita
 * servono al Banco per il portale ministeriale e restano nel solo CSV degli operatori; data e luogo si ricavano dal
 * codice fiscale (#174).
 *
 * @param lastName cognome dell'operatore
 * @param firstName nome dell'operatore
 * @param taxCode codice fiscale, {@code null} se la scheda è anonimizzata
 * @param birthDate data di nascita ricavata dal codice fiscale, {@code null} se non disponibile
 * @param birthPlace luogo di nascita ricavato dal codice fiscale, {@code null} se non disponibile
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
        String taxCode,
        LocalDate birthDate,
        String birthPlace,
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
