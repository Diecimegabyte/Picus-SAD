package picus.identity.application;

/**
 * Riga CSV che non ha prodotto un account.
 *
 * @param lineNumber numero della riga nel file, intestazione inclusa
 * @param reason motivo dello scarto
 */
public record DiscardedAccountCsvRow(int lineNumber, String reason) {
}
