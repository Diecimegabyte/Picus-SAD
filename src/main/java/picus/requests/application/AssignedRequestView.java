package picus.requests.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Richiesta accettata da un erogatore che l'utente risponde. Dati minimi: niente OPT richiedente,
 * altri candidati o storico.
 *
 * @param appointment l'appuntamento corrente (in programma o svolto); {@code null} se è da fissare
 * @param pastNotHeldAppointments eventuali appuntamenti precedenti segnati «Non svolto» (US-41)
 * @param canRecordOutcome {@code true} se l'erogatore può registrare l'esito adesso (appuntamento passato senza esito)
 * @param awaitingFutureOutcome {@code true} se c'è un appuntamento in programma non ancora trascorso
 */
public record AssignedRequestView(
        UUID requestId,
        String reference,
        String measureName,
        String recipientLabel,
        String note,
        String providerName,
        Instant acceptedAt,
        AppointmentView appointment,
        List<AppointmentView> pastNotHeldAppointments,
        boolean canRecordOutcome,
        boolean awaitingFutureOutcome) {
    public AssignedRequestView {
        pastNotHeldAppointments = pastNotHeldAppointments == null ? List.of() : List.copyOf(pastNotHeldAppointments);
    }
}
