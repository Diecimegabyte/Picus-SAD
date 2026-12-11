package picus.requests.domain;

import picus.shared.domain.EmailAddressDetector;
import picus.shared.domain.ItalianTaxCodeDetector;

/**
 * Esito dell'appuntamento già controllato (US-41): «Svolto» oppure «Non svolto» con un motivo scelto dall'elenco.
 * Solo quando il motivo è {@link AppointmentNotHeldReason#ALTRO} si specifica un breve testo di servizio, privo di
 * dati identificativi della persona assistita (QS-03).
 */
public record AppointmentOutcomeDetails(
        AppointmentOutcome outcome,
        AppointmentNotHeldReason notHeldReason,
        String otherReasonDetail) {

    public static final int OTHER_REASON_MAX = 300;

    public AppointmentOutcomeDetails {
        if (outcome == null) {
            throw new InvalidAppointmentException("outcome", "Scegliere se l'appuntamento si è svolto o no.");
        }
        if (outcome == AppointmentOutcome.SVOLTO) {
            notHeldReason = null;
            otherReasonDetail = null;
        } else {
            if (notHeldReason == null) {
                throw new InvalidAppointmentException("notHeldReason",
                        "Scegliere il motivo per cui l'appuntamento non si è svolto.");
            }
            if (notHeldReason == AppointmentNotHeldReason.ALTRO) {
                otherReasonDetail = cleanOtherReason(otherReasonDetail);
            } else {
                otherReasonDetail = null;
            }
        }
    }

    private static String cleanOtherReason(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidAppointmentException("otherReasonDetail", "Specificare il motivo.");
        }
        if (trimmed.length() > OTHER_REASON_MAX) {
            throw new InvalidAppointmentException("otherReasonDetail", "Al massimo " + OTHER_REASON_MAX + " caratteri.");
        }
        if (ItalianTaxCodeDetector.containsPossibleFiscalCode(trimmed)) {
            throw new InvalidAppointmentException("otherReasonDetail",
                    "Non inserire codici fiscali o altri dati della persona assistita.");
        }
        if (EmailAddressDetector.containsEmailAddress(trimmed)) {
            throw new InvalidAppointmentException("otherReasonDetail",
                    "Non inserire indirizzi email o altri dati della persona assistita.");
        }
        return trimmed;
    }
}
