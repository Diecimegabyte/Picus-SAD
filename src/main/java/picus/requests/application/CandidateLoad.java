package picus.requests.application;

import java.util.List;

/**
 * Capacità dichiarata e pratiche in carico di un candidato (US-31): informano la scelta del Banco, non la limitano.
 *
 * @param capacity fasce settimanali dichiarate per la misura, in forma breve; vuota se non dichiarate
 * @param acceptedThisQuarter proposte accettate con esito nel trimestre solare in corso
 * @param pending proposte ancora in attesa di risposta
 */
public record CandidateLoad(List<String> capacity, long acceptedThisQuarter, long pending) {
    public static final CandidateLoad NONE = new CandidateLoad(List.of(), 0, 0);

    public CandidateLoad {
        capacity = List.copyOf(capacity);
    }

    public long total() {
        return acceptedThisQuarter + pending;
    }
}
