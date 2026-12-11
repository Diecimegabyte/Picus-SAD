package picus.requests.web;

import org.springframework.ui.Model;
import org.springframework.validation.Errors;
import picus.requests.domain.AppointmentNotHeldReason;
import picus.requests.domain.AppointmentOutcome;
import picus.requests.domain.AppointmentOutcomeDetails;
import picus.requests.domain.InvalidAppointmentException;

/**
 * Campi dell'esito dell'appuntamento come arrivano dalla pagina (US-41).
 * Un valore mancante o non valido produce un errore accanto al campo, senza pagine d'errore.
 */
public record AppointmentOutcomeForm(String outcome, String notHeldReason, String otherReasonDetail) {

    static AppointmentOutcomeForm empty() {
        return new AppointmentOutcomeForm("", "", "");
    }

    static void prepareModel(Model model, AppointmentOutcomeForm form, String action) {
        model.addAttribute("outcomeForm", form);
        model.addAttribute("outcomes", AppointmentOutcome.values());
        model.addAttribute("notHeldReasons", AppointmentNotHeldReason.values());
        model.addAttribute("outcomeAction", action);
    }

    AppointmentOutcomeDetails toDetails(Errors errors) {
        AppointmentOutcome chosenOutcome = parseEnum(outcome, AppointmentOutcome.class);
        if (chosenOutcome == null) {
            errors.rejectValue("outcome", "outcome.missing", "Scegliere se l'appuntamento si è svolto o no.");
        }
        AppointmentNotHeldReason chosenReason = null;
        if (chosenOutcome == AppointmentOutcome.NON_SVOLTO) {
            chosenReason = parseEnum(notHeldReason, AppointmentNotHeldReason.class);
            if (chosenReason == null) {
                errors.rejectValue("notHeldReason", "outcome.reason",
                        "Scegliere il motivo per cui l'appuntamento non si è svolto.");
            } else if (chosenReason == AppointmentNotHeldReason.ALTRO
                    && (otherReasonDetail == null || otherReasonDetail.isBlank())) {
                errors.rejectValue("otherReasonDetail", "outcome.otherReasonDetail", "Specificare il motivo.");
            }
        }
        if (errors.hasErrors()) {
            return null;
        }
        try {
            return new AppointmentOutcomeDetails(chosenOutcome, chosenReason, otherReasonDetail);
        } catch (InvalidAppointmentException e) {
            errors.rejectValue(e.getField(), "outcome.invalid", e.getMessage());
            return null;
        }
    }

    private static <E extends Enum<E>> E parseEnum(String value, Class<E> enumType) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(enumType, value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
