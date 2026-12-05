package picus.identity.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import picus.identity.application.PasswordResetService;

/**
 * Pagine per reimpostare la password dimenticata, con link via email (US-02, Fase C).
 */
@Controller
@RequiredArgsConstructor
@Slf4j
class PasswordResetController {

    private static final String REQUEST_VIEW = "identity/password-reset-request";
    private static final String RESET_VIEW = "identity/password-reset";

    private final PasswordResetService passwordResetService;

    /**
     * Mostra il form per chiedere il link.
     *
     * @return la vista di richiesta
     */
    @GetMapping("/password-reset/request")
    String showRequestForm() {
        return REQUEST_VIEW;
    }

    /**
     * Richiede il link. La risposta è sempre la stessa, anche se l'email non esiste.
     *
     * @param email email o username inseriti
     * @param model modello della vista
     * @return la vista di conferma
     */
    @PostMapping("/password-reset/request")
    String requestReset(@RequestParam(defaultValue = "") String email, Model model) {
        if (!email.isBlank()) {
            try {
                passwordResetService.requestReset(email.trim());
            } catch (MailException e) {
                log.warn("Invio email di reset fallito");
            }
        }
        model.addAttribute("sent", true);
        return REQUEST_VIEW;
    }

    /**
     * Mostra il form per la nuova password, con il token del link.
     *
     * @param token token ricevuto nel link
     * @param model modello della vista
     * @return la vista di nuova password
     */
    @GetMapping("/password-reset")
    String showResetForm(@RequestParam String token, Model model) {
        model.addAttribute("form", new PasswordResetForm(token, "", ""));
        return RESET_VIEW;
    }

    /**
     * Imposta la nuova password usando il token del link.
     *
     * @param form dati del form
     * @param result esito della validazione
     * @return la vista in caso di errore, altrimenti il redirect alla pagina di login
     */
    @PostMapping("/password-reset")
    String resetPassword(@Valid @ModelAttribute("form") PasswordResetForm form, BindingResult result) {
        if (result.hasErrors()) {
            return RESET_VIEW;
        }
        if (!form.newPassword().equals(form.confirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "Le due password non coincidono");
            return RESET_VIEW;
        }
        try {
            passwordResetService.resetPassword(form.token(), form.newPassword());
        } catch (IllegalArgumentException e) {
            result.reject("reset", e.getMessage());
            return RESET_VIEW;
        }
        return "redirect:/login?reset";
    }
}
