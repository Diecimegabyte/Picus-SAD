package picus.requests.application;

import java.util.List;
import java.util.stream.Stream;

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

    /**
     * Le righe delle quattro sezioni, nell'ordine in cui la pagina le mostra: è il contenuto del CSV della coda (US-33).
     *
     * @return Inviate, In lavorazione, Accettate e Rifiutate mostrate
     */
    public List<BancoRequestRow> rowsAsShown() {
        return Stream.of(submitted, inProgress, accepted, rejected).flatMap(List::stream).toList();
    }

    /**
     * Pratiche In lavorazione con una proposta oltre la soglia del promemoria (US-29).
     *
     * @return quante sono da sollecitare
     */
    public long toRemindCount() {
        return inProgress.stream().filter(BancoRequestRow::reminderDue).count();
    }
}
