package picus.requests.application;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Da quanto la proposta aperta di una pratica In lavorazione aspetta la risposta del candidato (US-29).
 *
 * @param proposedAt quando il Banco ha registrato la proposta
 * @param waitingDays giorni interi trascorsi dalla proposta, contati come l'attesa dell'elenco Banco
 * @param reminderDue true se la soglia è superata: la proposta è «da sollecitare»
 * @param reminderFrom primo giorno lavorativo in cui la proposta diventa da sollecitare
 * @param thresholdWorkingDays soglia configurata, in giorni lavorativi
 */
public record ProposalWait(Instant proposedAt, long waitingDays, boolean reminderDue, LocalDate reminderFrom,
        int thresholdWorkingDays) {

    /**
     * Testo breve mostrato nell'elenco e nel dettaglio.
     *
     * @return per esempio «in attesa da 4 giorni»
     */
    public String waitingLabel() {
        if (waitingDays == 0) { return "in attesa da meno di un giorno"; }
        return waitingDays == 1 ? "in attesa da 1 giorno" : "in attesa da " + waitingDays + " giorni";
    }
}
