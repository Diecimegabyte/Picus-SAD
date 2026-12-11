package picus.requests.application;

import java.time.Instant;
import java.util.UUID;
import picus.requests.domain.Appointment;
import picus.requests.domain.AppointmentMode;
import picus.requests.domain.AppointmentNotHeldReason;
import picus.requests.domain.AppointmentOutcome;

/**
 * Appuntamento per le pagine: in presenza luogo e referente, a distanza il collegamento (l'altro campo è vuoto),
 * più l'eventuale esito registrato dopo l'orario (US-41).
 */
public record AppointmentView(
        UUID id,
        Instant startsAt,
        AppointmentMode mode,
        String place,
        String contactPerson,
        String videoLink,
        AppointmentOutcome outcome,
        AppointmentNotHeldReason notHeldReason,
        String otherReasonDetail,
        Instant outcomeRecordedAt) {

    public static AppointmentView of(Appointment appointment) {
        return new AppointmentView(
                appointment.getId(),
                appointment.getStartsAt(),
                appointment.getMode(),
                appointment.getPlace(),
                appointment.getContactPerson(),
                appointment.getVideoLink(),
                appointment.getOutcome(),
                appointment.getNotHeldReason(),
                appointment.getOtherReasonDetail(),
                appointment.getOutcomeRecordedAt());
    }

    public boolean isHeld() { return outcome == AppointmentOutcome.SVOLTO; }

    public boolean isNotHeld() { return outcome == AppointmentOutcome.NON_SVOLTO; }

    public boolean isPendingOutcome() { return outcome == null; }

    public boolean isAwaitingOutcomeAt(Instant now) { return outcome == null && startsAt.isBefore(now); }

    public String reasonText() {
        if (notHeldReason == null) {
            return null;
        }
        if (notHeldReason == AppointmentNotHeldReason.ALTRO && otherReasonDetail != null) {
            return notHeldReason.getLabel() + ": " + otherReasonDetail;
        }
        return notHeldReason.getLabel();
    }
}
