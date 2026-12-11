package picus.requests.domain;

/**
 * Esito dell'appuntamento già controllato (US-41): «Svolto» oppure «Non svolto» con un motivo scelto dall'elenco
 * (incluso {@link AppointmentNotHeldReason#ALTRO}, senza campo di testo libero).
 */
public record AppointmentOutcomeDetails(
        AppointmentOutcome outcome,
        AppointmentNotHeldReason notHeldReason) {

    public AppointmentOutcomeDetails {
        if (outcome == null) {
            throw new InvalidAppointmentException("outcome", "Scegliere se l'appuntamento si è svolto o no.");
        }
        if (outcome == AppointmentOutcome.SVOLTO) {
            notHeldReason = null;
        } else if (notHeldReason == null) {
            throw new InvalidAppointmentException("notHeldReason",
                    "Scegliere il motivo per cui l'appuntamento non si è svolto.");
        }
    }
}