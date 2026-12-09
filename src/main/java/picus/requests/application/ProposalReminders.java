package picus.requests.application;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Regole del promemoria per le proposte senza risposta (US-29): da quanto aspetta la proposta, quando diventa da
 * sollecitare e che cosa propone il Banco al candidato.
 *
 * <p>La soglia si imposta con {@code picus.requests.proposal-reminder.working-days} (valore iniziale 3, da confermare
 * con il committente). Una proposta è da sollecitare quando sono passati per intero tanti giorni lavorativi quanti la
 * soglia, senza contare il giorno della proposta: proposta di lunedì, da sollecitare dal venerdì.
 */
@Component
public class ProposalReminders {
    private static final ZoneId ROME = ZoneId.of("Europe/Rome");

    private final int thresholdWorkingDays;
    private final String baseUrl;

    public ProposalReminders(@Value("${picus.requests.proposal-reminder.working-days:3}") int thresholdWorkingDays,
            @Value("${picus.base-url}") String baseUrl) {
        if (thresholdWorkingDays < 1) {
            throw new IllegalArgumentException("La soglia del promemoria deve essere di almeno un giorno lavorativo.");
        }
        this.thresholdWorkingDays = thresholdWorkingDays;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /**
     * Attesa di una proposta aperta.
     *
     * @param proposedAt quando è stata registrata la proposta
     * @param now istante di riferimento
     * @return giorni di attesa e stato del promemoria
     */
    public ProposalWait waitOf(Instant proposedAt, Instant now) {
        LocalDate lastDayToAnswer = WorkingDays.plusWorkingDays(proposedAt.atZone(ROME).toLocalDate(), thresholdWorkingDays);
        boolean due = now.atZone(ROME).toLocalDate().isAfter(lastDayToAnswer);
        return new ProposalWait(proposedAt, RequestService.daysBetween(proposedAt, now), due,
            WorkingDays.plusWorkingDays(lastDayToAnswer, 1), thresholdWorkingDays);
    }

    /**
     * Promemoria per il candidato che risponde dal proprio account. Il Centro PICUS non ha un account e non riceve
     * comunicazioni: per lui non c'è promemoria.
     *
     * @param reference numero della pratica, già formattato
     * @param measureName nome della misura
     * @param organizationId OPT che risponde per il candidato, {@code null} se risponde un operatore
     * @param accountUserId operatore che risponde, {@code null} se risponde un'OPT
     * @return il testo da precompilare, {@code null} se il candidato non ha un account
     */
    public ProposalReminderDraft draft(String reference, String measureName, UUID organizationId, UUID accountUserId) {
        if (organizationId == null && accountUserId == null) { return null; }
        boolean opt = organizationId != null;
        String link = baseUrl + (opt ? "/opt/proposals" : "/operatore/proposals");
        String content = "La proposta del Banco per la pratica " + reference + " (misura: " + measureName
            + ") attende ancora la tua risposta.\n\n"
            + "Puoi accettarla o rifiutarla dalla pagina «Proposte» di PICUS: " + link + "\n\n"
            + "Se non puoi prenderla in carico, rifiutala: il Banco potrà proporla subito a un altro erogatore.";
        return new ProposalReminderDraft(opt ? "OPT_SCELTE" : "OPERATORI_SCELTI", opt ? organizationId : accountUserId,
            "Promemoria: proposta per la pratica " + reference + " in attesa di risposta", content);
    }
}
