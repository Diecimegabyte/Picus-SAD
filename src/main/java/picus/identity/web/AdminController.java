package picus.identity.web;

import jakarta.validation.Valid;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.identity.application.AccountAdministrationService;
import picus.identity.application.AccountCsvImportService;
import picus.identity.application.AccountNotFoundException;
import picus.identity.application.ManagedAccount;
import picus.identity.application.NewOperatorAccount;
import picus.identity.application.NewOptAccount;
import picus.identity.domain.OperatorType;
import picus.organizations.api.MunicipalityDirectory;

/**
 * Area dell'Amministratore Account: elenco, creazione, modifica e revoca degli account di OPT e di
 * Operatori pagati dal Banco (US-01). Le pagine sono sotto {@code /admin/**}, riservate al ruolo
 * (ADR-005); il servizio ripete il controllo.
 */
@Controller
@RequiredArgsConstructor
public class AdminController {

    private static final String LIST_VIEW = "identity/admin";
    private static final String NEW_OPT_VIEW = "identity/account-new-opt";
    private static final String NEW_OPERATOR_VIEW = "identity/account-new-operator";
    private static final String EDIT_VIEW = "identity/account-edit";
    private static final String IMPORT_VIEW = "identity/account-import";

    private final AccountAdministrationService accounts;
    private final AccountCsvImportService csvImport;
    private final MunicipalityDirectory municipalities;

    /**
     * Elenco degli account gestiti, anche revocati.
     *
     * @param model modello della vista
     * @return la vista con l'elenco
     */
    @GetMapping("/admin")
    String dashboard(Model model) {
        model.addAttribute("accounts", accounts.listAccounts());
        return LIST_VIEW;
    }

    @GetMapping("/admin/accounts/import")
    String importForm() {
        return IMPORT_VIEW;
    }

    /**
     * Importa gli account dal CSV SAP senza inviare le credenziali.
     *
     * @param file file CSV selezionato dall'Amministratore
     * @param redirect attributi per il riepilogo
     * @return la pagina di importazione con il riepilogo o l'errore strutturale
     */
    @PostMapping("/admin/accounts/import")
    String importCsv(@RequestParam("file") MultipartFile file, RedirectAttributes redirect) throws IOException {
        try {
            redirect.addFlashAttribute("importResult", csvImport.importCsv(file.getBytes()));
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin/accounts/import";
    }

    /**
     * Form di creazione di un account OPT.
     *
     * @param model modello della vista
     * @return la vista del form
     */
    @GetMapping("/admin/accounts/new-opt")
    String newOptForm(Model model) {
        model.addAttribute("form", NewOptAccountForm.empty());
        model.addAttribute("comuniPerProvincia", municipalities.byProvince());
        return NEW_OPT_VIEW;
    }

    /**
     * Crea un account OPT con la sua anagrafica. Le credenziali non vengono inviate (criterio 2).
     *
     * @param form dati del form
     * @param result esito della validazione
     * @param redirect attributi per la pagina successiva
     * @return il form in caso di errore, altrimenti l'elenco
     */
    @PostMapping("/admin/accounts/opt")
    String createOpt(@Valid @ModelAttribute("form") NewOptAccountForm form, BindingResult result,
            RedirectAttributes redirect, Model model) {
        model.addAttribute("comuniPerProvincia", municipalities.byProvince());
        if (!isValidNewAccount(form.initialPassword(), form.confirmPassword(), result)) {
            return NEW_OPT_VIEW;
        }
        try {
            accounts.createOptAccount(new NewOptAccount(form.username(), form.email(), form.initialPassword(),
                form.name(), form.municipalityCode(), form.address(), form.taxCode(), form.contactPerson()));
        } catch (IllegalArgumentException e) {
            result.reject("invalid", e.getMessage());
            return NEW_OPT_VIEW;
        }
        redirect.addFlashAttribute("created", form.username().trim());
        return "redirect:/admin";
    }

    /**
     * Form di creazione di un account di Operatore pagato dal Banco.
     *
     * @param model modello della vista
     * @return la vista del form
     */
    @GetMapping("/admin/accounts/new-operator")
    String newOperatorForm(Model model) {
        model.addAttribute("form", NewOperatorAccountForm.empty());
        model.addAttribute("operatorTypes", OperatorType.values());
        return NEW_OPERATOR_VIEW;
    }

    /**
     * Crea un account di Operatore pagato dal Banco. Le credenziali non vengono inviate (criterio 2).
     *
     * @param form dati del form
     * @param result esito della validazione
     * @param model modello della vista
     * @param redirect attributi per la pagina successiva
     * @return il form in caso di errore, altrimenti l'elenco
     */
    @PostMapping("/admin/accounts/operator")
    String createOperator(@Valid @ModelAttribute("form") NewOperatorAccountForm form, BindingResult result,
            Model model, RedirectAttributes redirect) {
        model.addAttribute("operatorTypes", OperatorType.values());
        if (!isValidNewAccount(form.initialPassword(), form.confirmPassword(), result)) {
            return NEW_OPERATOR_VIEW;
        }
        try {
            accounts.createOperatorAccount(new NewOperatorAccount(form.username(), form.email(),
                form.initialPassword(), form.type(), form.fullName(), form.phone()));
        } catch (IllegalArgumentException e) {
            result.reject("invalid", e.getMessage());
            return NEW_OPERATOR_VIEW;
        }
        redirect.addFlashAttribute("created", form.username().trim());
        return "redirect:/admin";
    }

    /**
     * Form di modifica di un account.
     *
     * @param id identificativo dell'account
     * @param model modello della vista
     * @return la vista del form
     */
    @GetMapping("/admin/accounts/{id}/edit")
    String editForm(@PathVariable UUID id, Model model) {
        ManagedAccount account = accounts.find(id);
        model.addAttribute("form", new EditAccountForm(
            account.email(), account.operatorType(), account.fullName(), account.phone()));
        return editView(account, model);
    }

    /**
     * Salva le modifiche a un account.
     *
     * @param id identificativo dell'account
     * @param form dati del form
     * @param result esito della validazione
     * @param model modello della vista
     * @param redirect attributi per la pagina successiva
     * @return il form in caso di errore, altrimenti l'elenco
     */
    @PostMapping("/admin/accounts/{id}")
    String update(@PathVariable UUID id, @Valid @ModelAttribute("form") EditAccountForm form, BindingResult result,
            Model model, RedirectAttributes redirect) {
        ManagedAccount account = accounts.find(id);
        if (result.hasErrors()) {
            return editView(account, model);
        }
        try {
            if (account.isOpt()) {
                accounts.updateOptAccount(id, form.email());
            } else {
                accounts.updateOperatorAccount(id, form.email(), form.type(), form.fullName(), form.phone());
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            result.reject("invalid", e.getMessage());
            return editView(account, model);
        }
        redirect.addFlashAttribute("updated", account.username());
        return "redirect:/admin";
    }

    /**
     * Revoca un account (criteri 3 e 4).
     *
     * @param id identificativo dell'account
     * @param redirect attributi per la pagina successiva
     * @return l'elenco
     */
    @PostMapping("/admin/accounts/{id}/revoke")
    String revoke(@PathVariable UUID id, RedirectAttributes redirect) {
        ManagedAccount account = accounts.find(id);
        try {
            accounts.revoke(id);
            redirect.addFlashAttribute("revoked", account.username());
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @ExceptionHandler(AccountNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    String notFound() {
        return "Account non trovato.";
    }

    private String editView(ManagedAccount account, Model model) {
        model.addAttribute("account", account);
        model.addAttribute("operatorTypes", OperatorType.values());
        return EDIT_VIEW;
    }

    private static boolean isValidNewAccount(String password, String confirmation, BindingResult result) {
        if (result.hasErrors()) {
            return false;
        }
        if (!password.equals(confirmation)) {
            result.rejectValue("confirmPassword", "mismatch", "Le due password non coincidono");
            return false;
        }
        return true;
    }
}
