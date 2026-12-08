package picus.identity.web;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import picus.identity.application.AccountPrivacyService;
import picus.identity.application.ManagedAccount;
import picus.identity.application.MfaService;
import picus.identity.application.NewOperatorAccount;
import picus.identity.application.NewOptAccount;
import picus.identity.domain.OperatorType;
import picus.organizations.api.MunicipalityDirectory;

/**
 * Area dell'Amministratore Account: elenco, creazione, modifica, revoca ed esercizio dei diritti GDPR
 * (export e anonimizzazione) degli account di OPT e di Operatori pagati dal Banco (US-01, #175).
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
    private final AccountPrivacyService privacyService;
    private final MfaService mfa;
    private final MunicipalityDirectory municipalities;

    @GetMapping("/admin")
    String dashboard(
            Model model,
            org.springframework.security.core.Authentication authentication,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        model.addAttribute("accounts", accounts.listAccounts());
        model.addAttribute("mfaAccounts", mfa.listAccounts());
        model.addAttribute("currentUsername", authentication.getName());
        return LIST_VIEW;
    }

    @PostMapping("/admin/accounts/{id}/mfa/reset")
    String resetMfa(@PathVariable UUID id, org.springframework.security.core.Authentication authentication,
                    RedirectAttributes redirect) {
        try {
            var result = mfa.reset(id, authentication.getName());
            redirect.addFlashAttribute("mfaReset", true);
            redirect.addFlashAttribute("mfaResetAuthorization", result.authorizationCode());
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin";
    }

    @GetMapping("/admin/accounts/import")
    String importForm() {
        return IMPORT_VIEW;
    }

    @PostMapping("/admin/accounts/import")
    String importCsv(@RequestParam("file") MultipartFile file, RedirectAttributes redirect) throws IOException {
        try {
            redirect.addFlashAttribute("importResult", csvImport.importCsv(file.getBytes()));
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin/accounts/import";
    }

    @GetMapping("/admin/accounts/new-opt")
    String newOptForm(Model model) {
        model.addAttribute("form", NewOptAccountForm.empty());
        model.addAttribute("comuniPerProvincia", municipalities.byProvince());
        return NEW_OPT_VIEW;
    }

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

    @GetMapping("/admin/accounts/new-operator")
    String newOperatorForm(Model model) {
        model.addAttribute("form", NewOperatorAccountForm.empty());
        model.addAttribute("operatorTypes", OperatorType.values());
        return NEW_OPERATOR_VIEW;
    }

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

    @GetMapping("/admin/accounts/{id}/edit")
    String editForm(@PathVariable UUID id, Model model) {
        ManagedAccount account = accounts.find(id);
        model.addAttribute("form", new EditAccountForm(
                account.email(), account.operatorType(), account.fullName(), account.phone()));
        return editView(account, model);
    }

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

    /**
     * Esporta i dati personali riferiti all'account in formato JSON o CSV (artt. 15 e 20 GDPR, #175).
     */
    @GetMapping("/admin/accounts/{id}/export")
    ResponseEntity<byte[]> exportAccount(@PathVariable UUID id,
                                         @RequestParam(defaultValue = "json") String format) {
        String normalized = format == null ? "json" : format.trim().toLowerCase(Locale.ROOT);
        byte[] content;
        MediaType mediaType;
        String extension;
        if ("csv".equals(normalized)) {
            content = privacyService.exportAsCsv(id);
            mediaType = new MediaType("text", "csv", StandardCharsets.UTF_8);
            extension = "csv";
        } else if ("json".equals(normalized)) {
            content = privacyService.exportAsJson(id);
            mediaType = MediaType.APPLICATION_JSON;
            extension = "json";
        } else {
            return ResponseEntity.badRequest().build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("picus-account-" + id + "." + extension, StandardCharsets.UTF_8)
                .build());
        headers.setCacheControl("no-store");
        return new ResponseEntity<>(content, headers, HttpStatus.OK);
    }

    /**
     * Anonimizza definitivamente un account già revocato (art. 17.3.b GDPR, #175).
     */
    @PostMapping("/admin/accounts/{id}/anonymize")
    String anonymize(@PathVariable UUID id, RedirectAttributes redirect) {
        ManagedAccount account = accounts.find(id);
        try {
            privacyService.anonymizeAccount(id);
            redirect.addFlashAttribute("anonymized", account.username());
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