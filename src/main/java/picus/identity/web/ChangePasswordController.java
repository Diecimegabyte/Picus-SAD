package picus.identity.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import picus.identity.application.PasswordService;

/**
 * Pagina di cambio password obbligatorio al primo accesso (US-02, Fase B).
 */
@Controller
@RequiredArgsConstructor
class ChangePasswordController {

    private static final String VIEW = "identity/change-password";

    private final PasswordService passwordService;

    /**
     * Mostra il form vuoto.
     *
     * @param model modello della vista
     * @return la vista di cambio password
     */
    @GetMapping("/account/password")
    String showForm(Model model) {
        model.addAttribute("form", new ChangePasswordForm("", "", ""));
        return VIEW;
    }

    /**
     * Cambia la password. Dopo il cambio l'utente esce e rientra con la nuova password: la sessione
     * vecchia non porta più l'obbligo di cambiarla.
     *
     * @param form dati del form
     * @param result esito della validazione
     * @param authentication utente autenticato
     * @param request richiesta corrente, per il logout
     * @param response risposta corrente, per il logout
     * @return la vista in caso di errore, altrimenti il redirect alla pagina di login
     */
    @PostMapping("/account/password")
    String changePassword(
            @Valid @ModelAttribute("form") ChangePasswordForm form,
            BindingResult result,
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response) {
        if (result.hasErrors()) {
            return VIEW;
        }
        if (!form.newPassword().equals(form.confirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "Le due password non coincidono");
            return VIEW;
        }
        try {
            passwordService.changePassword(authentication.getName(), form.currentPassword(), form.newPassword());
        } catch (IllegalArgumentException | IllegalStateException e) {
            result.reject("password", e.getMessage());
            return VIEW;
        }
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return "redirect:/login?passwordChanged";
    }
}
