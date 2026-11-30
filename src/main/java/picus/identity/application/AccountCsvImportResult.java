package picus.identity.application;

import java.util.List;

/**
 * Riepilogo dell'importazione CSV degli account.
 *
 * @param importedRows righe importate con successo
 * @param discardedRows righe scartate e relativo motivo
 */
public record AccountCsvImportResult(int importedRows, List<DiscardedAccountCsvRow> discardedRows) {

    public AccountCsvImportResult {
        discardedRows = List.copyOf(discardedRows);
    }

    public int discardedCount() {
        return discardedRows.size();
    }
}
