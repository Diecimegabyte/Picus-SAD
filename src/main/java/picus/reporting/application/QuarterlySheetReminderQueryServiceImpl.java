package picus.reporting.application;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.reporting.api.QuarterlySheetReminderQueryService;

/**
 * Implementazione di {@link QuarterlySheetReminderQueryService}: stessa regola della dashboard delle schede (US-18),
 * cioè account attivo e scheda non inviata, sul trimestre appena chiuso (prima della chiusura nessuno è in ritardo).
 */
@Service
@RequiredArgsConstructor
class QuarterlySheetReminderQueryServiceImpl implements QuarterlySheetReminderQueryService {

    private final OperatorQuarterlySheetService sheetService;

    @Override
    @Transactional(readOnly = true)
    public long operatorsToRemind() {
        BancoOperatorSheetsOverview overview = sheetService.overviewForBanco(sheetService.currentQuarter().previous());
        return overview.operatorStatuses().stream()
            .filter(row -> row.activeAccount() && row.status() != SectionOneDisplayStatus.SUBMITTED)
            .count();
    }
}
