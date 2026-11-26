package picus.providers.web;

import jakarta.validation.Valid;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import picus.catalog.api.CatalogQueryService;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.OrganizationQueryService;
import picus.providers.application.CreateBancoOperatorSheetCommand;
import picus.providers.application.CreateOptOperatorSheetCommand;
import picus.providers.application.OperatorSheetEditData;
import picus.providers.application.OperatorSheetService;
import picus.providers.application.OperatorSheetView;
import picus.providers.application.UpdateOperatorSheetCommand;
import picus.providers.domain.OperatorSheetCategory;

/**
 * Schede operatore del Banco (US-06): elenco, creazione e modifica. Solo l'Operatore del Banco vede questa area.
 */
@Controller
@RequestMapping("/banco/operators")
@PreAuthorize("hasRole('OPERATORE_BANCO')")
@RequiredArgsConstructor
public class OperatorSheetController {

    private final OperatorSheetService sheets;
    private final CatalogQueryService catalog;
    private final OrganizationQueryService organizations;
    private final MunicipalityDirectory directory;

    @GetMapping
    String list(Model model) {
        model.addAttribute("sheets", sheets.listSheets());
        return "providers/operator-sheets";
    }

    /** Il tipo scelto nella scheda: {@code BANCO} se manca o non è {@code OPT}. */
    @GetMapping("/new")
    String showNewForm(@RequestParam(defaultValue = "BANCO") String tipo, Model model) {
        OperatorSheetForm form = new OperatorSheetForm();
        form.setTipo("OPT".equals(tipo) ? "OPT" : "BANCO");
        return showForm(form, model, null);
    }

    @PostMapping("/new")
    String create(@Valid @ModelAttribute("form") OperatorSheetForm form, BindingResult result,
                  Model model, RedirectAttributes redirect) {
        checkTipo(form, result);
        if (!result.hasErrors()) {
            try {
                UUID id = form.isOpt()
                    ? sheets.createOptOperatorSheet(new CreateOptOperatorSheetCommand(form.getOrganizationId(),
                        form.getFullName(), form.getPhone(), form.getEmail(), form.getQualification(),
                        form.getMunicipalityCode(), form.getCoveredMunicipalityCodes(), form.getMeasureIds()))
                    : sheets.createBancoOperatorSheet(new CreateBancoOperatorSheetCommand(form.getAccountUserId(),
                        form.getQualification(), form.isInPerson(), form.isRemote(), form.getMunicipalityCode(),
                        form.getCoveredMunicipalityCodes(), form.getMeasureIds()));
                redirect.addFlashAttribute("success", "Scheda di «" + nameOf(id) + "» salvata.");
                return "redirect:/banco/operators";
            } catch (IllegalArgumentException e) {
                result.reject("Invalid", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                // Due invii contemporanei per lo stesso account: il vincolo uk_operator_sheet_account ferma il secondo.
                result.reject("Duplicate", "Questo operatore ha già una scheda.");
            }
        }
        return showForm(form, model, null);
    }

    @GetMapping("/{id}/edit")
    String showEditForm(@PathVariable UUID id, Model model) {
        OperatorSheetEditData current = findOr404(id);
        OperatorSheetForm form = new OperatorSheetForm();
        form.setTipo(tipoOf(current.view()));
        form.setQualification(current.view().qualification());
        form.setInPerson(current.view().inPerson());
        form.setRemote(current.view().remote());
        form.setFullName(current.view().fullName());
        form.setPhone(current.view().phone());
        form.setEmail(current.view().email());
        form.setMunicipalityCode(current.municipalityCode());
        form.setCoveredMunicipalityCodes(new HashSet<>(current.coveredMunicipalityCodes()));
        form.setMeasureIds(new HashSet<>(current.measureIds()));
        return showForm(form, model, current.view());
    }

    @PostMapping("/{id}/edit")
    String update(@PathVariable UUID id, @Valid @ModelAttribute("form") OperatorSheetForm form, BindingResult result,
                  Model model, RedirectAttributes redirect) {
        OperatorSheetEditData current = findOr404(id);
        form.setTipo(tipoOf(current.view()));
        if (current.view().contactsEditable()) {
            checkContacts(form, result);
        }
        if (!result.hasErrors()) {
            try {
                sheets.updateSheet(id, new UpdateOperatorSheetCommand(form.getQualification(), form.isInPerson(),
                    form.isRemote(), form.getFullName(), form.getPhone(), form.getEmail(), form.getMunicipalityCode(),
                    form.getCoveredMunicipalityCodes(), form.getMeasureIds()));
                redirect.addFlashAttribute("success", "Scheda di «" + nameOf(id) + "» salvata.");
                return "redirect:/banco/operators";
            } catch (IllegalArgumentException e) {
                result.reject("Invalid", e.getMessage());
            }
        }
        return showForm(form, model, current.view());
    }

    /** Campi che dipendono dal tipo, in creazione: l'operatore del Banco, oppure l'OPT e i suoi contatti. */
    private static void checkTipo(OperatorSheetForm form, BindingResult result) {
        if (!form.isOpt()) {
            if (form.getAccountUserId() == null) {
                result.rejectValue("accountUserId", "required", "Scegli l'operatore del Banco.");
            }
            return;
        }
        if (form.getOrganizationId() == null) {
            result.rejectValue("organizationId", "required", "Scegli l'OPT di appartenenza.");
        }
        checkContacts(form, result);
    }

    /** Contatti obbligatori, con un errore per campo (OPT e Centro PICUS). */
    private static void checkContacts(OperatorSheetForm form, BindingResult result) {
        if (isBlank(form.getFullName())) {
            result.rejectValue("fullName", "required", "Inserisci nome e cognome.");
        }
        if (isBlank(form.getPhone())) {
            result.rejectValue("phone", "required", "Inserisci il telefono.");
        }
        if (isBlank(form.getEmail())) {
            result.rejectValue("email", "required", "Inserisci l'email.");
        }
    }

    private String showForm(OperatorSheetForm form, Model model, OperatorSheetView sheet) {
        model.addAttribute("form", form);
        model.addAttribute("sheet", sheet);
        model.addAttribute("activeMeasures", catalog.activeMeasures());
        model.addAttribute("optList", organizations.findAllOpts());
        model.addAttribute("comuniPerProvincia", directory.byProvince());
        model.addAttribute("selezionatiPerProvincia", coveredPerProvince(form.getCoveredMunicipalityCodes()));
        if (sheet == null) {
            model.addAttribute("operatorsWithoutSheet", sheets.operatorsWithoutSheet());
        }
        return "providers/operator-sheet-form";
    }

    /** Comuni coperti scelti, contati per provincia: servono al riepilogo di ogni provincia. */
    private Map<String, Long> coveredPerProvince(Set<String> codes) {
        return codes.stream().map(directory::find).flatMap(Optional::stream)
            .collect(Collectors.groupingBy(Municipality::provinceCode, Collectors.counting()));
    }

    private OperatorSheetEditData findOr404(UUID id) {
        return sheets.findForEdit(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private String nameOf(UUID id) {
        return sheets.findSheet(id).map(OperatorSheetView::fullName).orElse("");
    }

    private static String tipoOf(OperatorSheetView view) {
        return view.category() == OperatorSheetCategory.OPERATORE_OPT ? "OPT" : "BANCO";
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
