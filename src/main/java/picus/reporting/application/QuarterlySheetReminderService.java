package picus.reporting.application;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Conta le schede da sollecitare con la stessa regola della dashboard (US-18): account attivo e scheda non inviata, sul
 * trimestre appena chiuso (prima della chiusura nessuno è in ritardo).
 *
 * <p>Servizio interno di {@code reporting}, usato dal livello web per il contatore del menu del Banco (#149, #211).
 */
@Service
@RequiredArgsConstructor
public class QuarterlySheetReminderService {

    private final OperatorQuarterlySheetService sheetService;

    /**
     * Operatori attivi con la scheda dell'ultimo trimestre chiuso in bozza o mancante. Solo per il Banco.
     *
     * @return quanti sono da sollecitare, 0 se nessuno
     */
    @Transactional(readOnly = true)
    public long operatorsToRemind() {
        BancoOperatorSheetsOverview overview = sheetService.overviewForBanco(sheetService.currentQuarter().previous());
        return overview.operatorStatuses().stream()
            .filter(row -> row.activeAccount() && row.status() != SectionOneDisplayStatus.SUBMITTED)
            .count();
    }
}
