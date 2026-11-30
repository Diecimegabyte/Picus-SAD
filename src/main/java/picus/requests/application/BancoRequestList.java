package picus.requests.application;

import java.util.List;

/**
 * Elenco Banco in quattro sezioni, ciascuna in ordine di arrivo (createdAt, poi id).
 * Le regole della coda FIFO sono già applicate: il template non confronta stati né posizioni.
 * Accettate e Rifiutate contengono solo le più recenti; {@code acceptedTotal} e {@code rejectedTotal} le contano tutte.
 */
public record BancoRequestList(List<BancoRequestRow> submitted, List<BancoRequestRow> inProgress,
        List<BancoRequestRow> accepted, List<BancoRequestRow> rejected, long acceptedTotal, long rejectedTotal) {
    public BancoRequestList {
        submitted = List.copyOf(submitted);
        inProgress = List.copyOf(inProgress);
        accepted = List.copyOf(accepted);
        rejected = List.copyOf(rejected);
    }
}
