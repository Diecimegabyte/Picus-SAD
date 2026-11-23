package picus.requests.application;

import java.util.List;

/**
 * Una pagina dello storico delle proposte, dalla più recente.
 *
 * @param rows proposte esitate della pagina
 * @param page numero della pagina, da 0
 * @param hasNext {@code true} se esistono proposte meno recenti
 */
public record ProposalHistoryPage(List<ProposalHistoryRow> rows, int page, boolean hasNext) { }
