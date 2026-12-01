package picus.requests.web;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import picus.requests.application.OutcomeHistoryRow;
import picus.requests.domain.ProposalStatus;
import picus.requests.domain.RequestStatus;

/**
 * Filtro per esito e normalizzazione della pagina dello storico: presentazione, come {@code BancoController.filtra}.
 * Il valore sconosciuto o assente mostra tutto. Le rifiutate includono le proposte chiuse dal rifiuto finale del Banco.
 */
final class HistoryFilter {
    static final String ACCETTATE = "accettate";
    static final String RIFIUTATE = "rifiutate";
    private static final Pattern DIGITS = Pattern.compile("\\d+");

    private HistoryFilter() { }

    /**
     * Converte il parametro di pagina in un intero non negativo:
     * valori assenti, negativi o non numerici tornano a {@code 0}; interi positivi oltre {@link Integer#MAX_VALUE}
     * vengono saturati a {@link Integer#MAX_VALUE}, lasciando al servizio il controllo del limite superiore.
     *
     * @param rawPage valore grezzo ricevuto dalla query string
     * @return numero di pagina non negativo
     */
    static int parsePage(String rawPage) {
        if (rawPage == null || rawPage.isBlank()) {
            return 0;
        }
        String trimmed = rawPage.trim();
        if (!DIGITS.matcher(trimmed).matches()) {
            return 0;
        }
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException overflow) {
            return Integer.MAX_VALUE;
        }
    }

    /**
     * Valore normalizzato del filtro da riproporre nel menu: {@link #ACCETTATE}, {@link #RIFIUTATE} o stringa vuota.
     *
     * @param esito valore ricevuto dalla richiesta, anche assente
     * @return valore riconosciuto, altrimenti vuoto
     */
    static String normalize(String esito) {
        String value = esito == null ? "" : esito.trim().toLowerCase(Locale.ROOT);
        return ACCETTATE.equals(value) || RIFIUTATE.equals(value) ? value : "";
    }

    /**
     * Esiti delle proposte da cercare nello storico: il filtro si applica nella query.
     *
     * @param esito valore ricevuto dalla richiesta, anche assente
     * @return esiti ammessi, mai {@link ProposalStatus#PENDING}
     */
    static Set<ProposalStatus> proposalOutcomes(String esito) {
        return switch (normalize(esito)) {
            case ACCETTATE -> EnumSet.of(ProposalStatus.ACCEPTED);
            case RIFIUTATE -> EnumSet.of(ProposalStatus.REFUSED, ProposalStatus.CANCELLED);
            default -> EnumSet.complementOf(EnumSet.of(ProposalStatus.PENDING));
        };
    }

    static List<OutcomeHistoryRow> outcomes(List<OutcomeHistoryRow> rows, String esito) {
        String filter = normalize(esito);
        return rows.stream().filter(row -> switch (filter) {
            case ACCETTATE -> row.outcome() == RequestStatus.ACCETTATA;
            case RIFIUTATE -> row.outcome() == RequestStatus.RIFIUTATA;
            default -> true;
        }).toList();
    }
}
