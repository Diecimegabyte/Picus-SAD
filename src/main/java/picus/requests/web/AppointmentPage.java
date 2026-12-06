package picus.requests.web;

import org.springframework.ui.Model;
import picus.requests.application.AppointmentTarget;
import picus.requests.domain.AppointmentMode;

/** Modello della pagina dell'appuntamento (US-36), uguale per erogatore con account e Banco. */
final class AppointmentPage {
    static final String VIEW = "requests/appuntamento";

    private AppointmentPage() {
    }

    /** Accettazione della proposta con l'appuntamento. */
    static String accept(Model model, AppointmentTarget target, AppointmentForm form, String action, String back) {
        model.addAttribute("title", "Accetta e fissa l'appuntamento");
        model.addAttribute("submitLabel", "Accetta e fissa l'appuntamento");
        model.addAttribute("accepting", true);
        return fill(model, target, form, action, back);
    }

    /** Appuntamento di una richiesta già accettata. */
    static String schedule(Model model, AppointmentTarget target, AppointmentForm form, String action, String back) {
        model.addAttribute("title", "Fissa l'appuntamento");
        model.addAttribute("submitLabel", "Fissa l'appuntamento");
        model.addAttribute("accepting", false);
        return fill(model, target, form, action, back);
    }

    private static String fill(Model model, AppointmentTarget target, AppointmentForm form, String action, String back) {
        model.addAttribute("target", target);
        model.addAttribute("form", form);
        model.addAttribute("action", action);
        model.addAttribute("back", back);
        model.addAttribute("modes", AppointmentMode.values());
        model.addAttribute("today", java.time.LocalDate.now(AppointmentForm.ROME));
        return VIEW;
    }
}
