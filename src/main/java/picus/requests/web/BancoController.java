package picus.requests.web;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.validation.BindingResult;
import picus.requests.domain.AppointmentDetails;
import picus.requests.domain.InvalidAppointmentException;
import picus.requests.domain.InvalidTransitionException;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;
import picus.providers.api.ProviderView;
import picus.requests.application.AppointmentService;
import picus.requests.application.BancoRequestCsv;
import picus.requests.application.BancoRequestRow;
import picus.requests.application.RequestNotFoundException;
import picus.requests.application.RequestService;
import picus.requests.domain.RequestStatus;

/** Operazioni riservate al Banco; le letture globali esistono solo nei casi d'uso Banco. */
@Controller
@RequiredArgsConstructor
@RequestMapping("/banco")
public class BancoController {
    private final RequestService requests;
    private final AppointmentService appointments;
    private final MunicipalityDirectory directory;
    private final OrganizationQueryService organizations;

    @GetMapping
    String dashboard(Model model) {
        var list = requests.listGroupedForBanco();
        model.addAttribute("list", list);
        model.addAttribute("next", list.submitted().stream().filter(BancoRequestRow::canOpen).findFirst().orElse(null));
        model.addAttribute("queueSize", list.submitted().size());
        model.addAttribute("inProgress", list.inProgress());
        model.addAttribute("acceptedCount", list.acceptedTotal());
        model.addAttribute("rejectedCount", list.rejectedTotal());
        return "requests/banco";
    }

    @GetMapping("/requests")
    String list(Model model) {
        model.addAttribute("list", requests.listGroupedForBanco());
        return "requests/banco-list";
    }

    /** CSV della coda (US-33): le stesse righe delle quattro sezioni della pagina, nello stesso ordine. */
    @GetMapping("/requests/export.csv")
    ResponseEntity<byte[]> listCsv() {
        return CsvDownload.of("picus-richieste.csv", BancoRequestCsv.of(requests.listGroupedForBanco().rowsAsShown()));
    }

    @GetMapping("/requests/closed")
    String closed(@RequestParam(required = false) String esito, @RequestParam(defaultValue = "0") int pagina, Model model) {
        boolean accepted = closedAccepted(esito);
        model.addAttribute("closed", requests.listClosedForBanco(
            accepted ? RequestStatus.ACCETTATA : RequestStatus.RIFIUTATA, Math.max(0, pagina)));
        model.addAttribute("esito", accepted ? HistoryFilter.ACCETTATE : HistoryFilter.RIFIUTATE);
        return "requests/banco-closed";
    }

    /** CSV delle chiuse con l'esito della pagina (US-33): tutte, non solo la pagina mostrata. */
    @GetMapping("/requests/closed/export.csv")
    ResponseEntity<byte[]> closedCsv(@RequestParam(required = false) String esito) {
        boolean accepted = closedAccepted(esito);
        List<BancoRequestRow> rows = requests.listAllClosedForBanco(accepted ? RequestStatus.ACCETTATA : RequestStatus.RIFIUTATA);
        return CsvDownload.of(accepted ? "picus-richieste-accettate.csv" : "picus-richieste-rifiutate.csv", BancoRequestCsv.of(rows));
    }

    /** Le chiuse sono due elenchi distinti: senza un esito riconosciuto si mostrano le rifiutate. */
    private static boolean closedAccepted(String esito) {
        return HistoryFilter.ACCETTATE.equals(HistoryFilter.normalize(esito));
    }

    @GetMapping("/requests/{id}")
    String detail(@PathVariable UUID id, @RequestParam(required = false) String q,
                  @RequestParam(required = false) String tipo, @RequestParam(required = false) String comune, Model model, RedirectAttributes redirect) {
        var details = requests.findForBanco(id).orElseThrow(RequestNotFoundException::new);
        if (details.actions().waitingInQueue()) {
            // Una Inviata in coda non mostra il dettaglio: si apre solo quando è la prima.
            redirect.addFlashAttribute("error", "Si apre solo la prima richiesta in coda.");
            return "redirect:/banco/requests";
        }
        model.addAttribute("request", details.request());
        model.addAttribute("number", details.number());
        model.addAttribute("proposals", details.proposals());
        model.addAttribute("pendingProposal", details.pendingProposal());
        model.addAttribute("banco", true);
        // Comune dell'OPT richiedente: riferimento della vicinanza, nel testo e sulla mappa.
        Municipality richiesta = organizations.findById(details.requestingOrganizationId())
            .map(OrganizationView::municipalityCode).flatMap(directory::find).orElse(null);
        model.addAttribute("providersTotal", details.candidates().size());
        var filtrati = filtra(details.candidates(), q, tipo, comune);
        model.addAttribute("providers", CandidatoProposto.elenco(filtrati,
            details.suggestedProviderId(), details.acceptedByCandidate(), richiesta != null));
        model.addAttribute("suggestedProviderId", details.suggestedProviderId());
        model.addAttribute("carichi", details.candidateLoads());
        model.addAttribute("comuneRichiesta", richiesta);
        // I conteggi restano su tutti i candidati; il comune del suggerito è "scelto" solo se il filtro lo mostra.
        UUID scelto = filtrati.stream().anyMatch(p -> p.id().equals(details.suggestedProviderId()))
            ? details.suggestedProviderId() : null;
        model.addAttribute("mappa", MappaCandidati.of(details.candidates(), details.candidateLoads(), scelto, richiesta,
            directory, "/banco/requests/" + id));
        model.addAttribute("q", q);
        model.addAttribute("tipo", tipo);
        model.addAttribute("comune", comune == null || comune.isBlank() ? null : comune.trim());
        model.addAttribute("actions", details.actions());
        model.addAttribute("appointment", details.appointment());
        model.addAttribute("appointmentHistory", details.appointmentHistory());
        return "requests/detail";
    }

    /**
     * Filtra per nome, sede o comune in cui lavora (senza distinzione di maiuscole) e per tipo, preservando la vicinanza.
     * {@code comune} arriva dai link della mappa: tiene solo chi la mappa conta in quel comune.
     */
    private static List<ProviderView> filtra(List<ProviderView> candidati, String q, String tipo, String comune) {
        String ricerca = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        return candidati.stream()
            .filter(p -> ricerca.isEmpty()
                || p.displayName().toLowerCase(Locale.ROOT).contains(ricerca)
                || p.municipality().toLowerCase(Locale.ROOT).contains(ricerca)
                || p.nearestMunicipality().toLowerCase(Locale.ROOT).contains(ricerca))
            .filter(p -> tipo == null || tipo.isBlank() || p.type().name().equals(tipo))
            .filter(p -> comune == null || comune.isBlank()
                || MappaCandidati.sullaMappa(p) && p.nearestMunicipality().equalsIgnoreCase(comune.trim()))
            .toList();
    }

    @PostMapping("/requests/{id}/take-charge")
    String takeCharge(@PathVariable UUID id, RedirectAttributes redirect) {
        requests.takeCharge(id);
        redirect.addFlashAttribute("success", "Richiesta presa in carico.");
        return redirect(id);
    }

    @PostMapping("/requests/{id}/propose")
    String propose(@PathVariable UUID id, @RequestParam UUID providerId, RedirectAttributes redirect) {
        try {
            requests.proposeToProvider(id, providerId);
            redirect.addFlashAttribute("success", "Proposta registrata.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return redirect(id);
    }

    @PostMapping("/requests/{id}/provider-refusal")
    String refusal(@PathVariable UUID id, @RequestParam UUID proposalId, RedirectAttributes redirect) {
        try {
            requests.recordProviderRefusal(id, proposalId);
            redirect.addFlashAttribute("success", "Rifiuto del candidato registrato.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return redirect(id);
    }

    /** Accettazione del Centro PICUS: il Banco la registra con l'appuntamento (US-42, criterio 8). */
    @GetMapping("/requests/{id}/accept")
    String acceptPage(@PathVariable UUID id, @RequestParam UUID proposalId, Model model, RedirectAttributes redirect) {
        try {
            return AppointmentPage.accept(model, requests.findProposalToAcceptForBanco(id, proposalId),
                AppointmentForm.empty(), "/banco/requests/" + id + "/accept", "/banco/requests/" + id);
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return redirect(id);
        }
    }

    @PostMapping("/requests/{id}/accept")
    String accept(@PathVariable UUID id, @RequestParam UUID proposalId, @ModelAttribute("form") AppointmentForm form,
                  BindingResult errors, Model model, RedirectAttributes redirect) {
        try {
            AppointmentDetails details = form.toDetails(errors);
            if (details != null) {
                appointments.acceptForCentro(id, proposalId, details);
                redirect.addFlashAttribute("success", "Accettazione e appuntamento registrati. L'OPT richiedente riceve una notifica.");
                return redirect(id);
            }
        } catch (InvalidAppointmentException e) {
            AppointmentForm.reject(e, errors);
        } catch (IllegalArgumentException e) {
            // Una proposta già chiusa resta un 409, come per il rifiuto del candidato.
            redirect.addFlashAttribute("error", e.getMessage());
            return redirect(id);
        } catch (ObjectOptimisticLockingFailureException e) {
            redirect.addFlashAttribute("error", "La proposta ha già ricevuto una risposta. Aggiornare la pagina.");
            return redirect(id);
        }
        // La pratica può essere cambiata da un'altra scheda mentre l'operatore correggeva il modulo.
        try {
            return AppointmentPage.accept(model, requests.findProposalToAcceptForBanco(id, proposalId), form,
                "/banco/requests/" + id + "/accept", "/banco/requests/" + id);
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return redirect(id);
        }
    }

    /** Richieste accettate che aspettano l'appuntamento: le fissa il Banco (US-42, criterio 7). */
    @GetMapping("/appointments")
    String toSchedule(Model model) {
        model.addAttribute("toSchedule", appointments.listToScheduleForBanco());
        return "requests/banco-da-fissare";
    }

    /** Richiesta accettata senza appuntamento: il Banco lo fissa, per qualunque erogatore (US-42, criterio 3). */
    @GetMapping("/requests/{id}/appointment")
    String schedulePage(@PathVariable UUID id, Model model, RedirectAttributes redirect) {
        try {
            return AppointmentPage.schedule(model, appointments.findAcceptedWithoutAppointmentForBanco(id),
                AppointmentForm.empty(), "/banco/requests/" + id + "/appointment", "/banco/requests/" + id);
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return redirect(id);
        }
    }

    @PostMapping("/requests/{id}/appointment")
    String schedule(@PathVariable UUID id, @ModelAttribute("form") AppointmentForm form, BindingResult errors,
                    Model model, RedirectAttributes redirect) {
        try {
            AppointmentDetails details = form.toDetails(errors);
            if (details != null) {
                appointments.scheduleForBanco(id, details);
                redirect.addFlashAttribute("success", "Appuntamento fissato. L'OPT richiedente e l'erogatore ricevono una notifica.");
                return redirect(id);
            }
        } catch (InvalidAppointmentException e) {
            AppointmentForm.reject(e, errors);
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return redirect(id);
        } catch (ObjectOptimisticLockingFailureException e) {
            redirect.addFlashAttribute("error", "L'appuntamento di questa richiesta è già fissato. Aggiornare la pagina.");
            return redirect(id);
        }
        try {
            return AppointmentPage.schedule(model, appointments.findAcceptedWithoutAppointmentForBanco(id), form,
                "/banco/requests/" + id + "/appointment", "/banco/requests/" + id);
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return redirect(id);
        }
    }

    /** Pagina precompilata per spostare un appuntamento futuro. */
    @GetMapping("/requests/{id}/appointment/edit")
    String movePage(@PathVariable UUID id, Model model, RedirectAttributes redirect) {
        try {
            picus.requests.domain.AppointmentDetails details = appointments.existingDetailsForBanco(id);
            return AppointmentPage.move(model, appointments.findAppointmentForBanco(id),
                AppointmentForm.from(details), "/banco/requests/" + id + "/appointment/edit",
                "/banco/requests/" + id);
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return redirect(id);
        }
    }

    @PostMapping("/requests/{id}/appointment/edit")
    String move(@PathVariable UUID id, @ModelAttribute("form") AppointmentForm form, BindingResult errors,
                Model model, RedirectAttributes redirect) {
        try {
            AppointmentDetails details = form.toDetails(errors);
            if (details != null) {
                appointments.moveForBanco(id, details);
                redirect.addFlashAttribute("success", "Appuntamento spostato. L'OPT richiedente e l'erogatore ricevono una notifica.");
                return redirect(id);
            }
        } catch (InvalidAppointmentException e) {
            AppointmentForm.reject(e, errors);
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return redirect(id);
        } catch (ObjectOptimisticLockingFailureException e) {
            redirect.addFlashAttribute("error", "L'appuntamento è stato modificato da un'altra scheda. Aggiornare la pagina.");
            return redirect(id);
        }
        try {
            return AppointmentPage.move(model, appointments.findAppointmentForBanco(id), form,
                "/banco/requests/" + id + "/appointment/edit", "/banco/requests/" + id);
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return redirect(id);
        }
    }

    @PostMapping("/requests/{id}/appointment/cancel")
    String cancel(@PathVariable UUID id, @RequestParam(required = false) String reason, RedirectAttributes redirect) {
        try {
            appointments.cancelForBanco(id, reason);
            redirect.addFlashAttribute("success", "Appuntamento annullato. L'OPT richiedente e l'erogatore ricevono una notifica.");
        } catch (InvalidTransitionException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } catch (ObjectOptimisticLockingFailureException e) {
            redirect.addFlashAttribute("error", "L'appuntamento è stato modificato da un'altra scheda. Aggiornare la pagina.");
        }
        return redirect(id);
    }

    @PostMapping("/requests/{id}/reject")
    String reject(@PathVariable UUID id, @RequestParam(required = false) String reason, RedirectAttributes redirect) {
        try {
            requests.rejectRequest(id, reason);
            redirect.addFlashAttribute("success", "Richiesta rifiutata definitivamente.");
        } catch (IllegalArgumentException e) {
            // Il messaggio non riporta la motivazione: la nota resta fuori dai log e dalla risposta.
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return redirect(id);
    }

    @GetMapping("/history")
    String history(@RequestParam(required = false) String esito, @RequestParam(required = false) String pagina, Model model) {
        String filter = HistoryFilter.normalize(esito);
        model.addAttribute("history", requests.listProposalHistoryForBanco(HistoryFilter.proposalOutcomes(filter), HistoryFilter.parsePage(pagina)));
        model.addAttribute("esito", filter);
        model.addAttribute("view", "banco");
        return "requests/history";
    }

    private String redirect(UUID id) { return "redirect:/banco/requests/" + id; }
}
