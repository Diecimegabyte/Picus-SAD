package picus.reporting.web;

import java.security.Principal;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import picus.reporting.application.QuarterlySheetReminderService;

/**
 * Mette nelle pagine del Banco il contatore delle schede da sollecitare (US-18, #149, #211).
 *
 * <p>È {@code reporting} a dare il numero alla pagina, non il guscio a chiederlo: {@code shell} mostra i contatori che
 * trova in {@code menuBadges} e non conosce questo modulo (ADR-011, regola {@code shellDependsOnlyOnAllowedModuleApis}).
 */
@Slf4j
@ControllerAdvice
@RequiredArgsConstructor
class SheetReminderMenuAdvice {

    /** Voce «Schede operatori» del menu del Banco, la stessa pagina di {@link BancoOperatorSheetsController}. */
    static final String SHEETS_PATH = "/banco/reporting/sheets";

    /** Opzionale: le slice di test web che non caricano il servizio ottengono il menu senza contatore. */
    private final ObjectProvider<QuarterlySheetReminderService> reminders;

    /**
     * Contatori aggiunti al menu comune, per percorso di voce.
     *
     * @param principal utente corrente; {@code null} per chi non ha fatto l'accesso
     * @return il numero di operatori da sollecitare sulla voce delle schede; vuoto per gli altri ruoli o se è zero
     */
    @ModelAttribute("menuBadges")
    Map<String, Long> menuBadges(Principal principal) {
        QuarterlySheetReminderService service = isBanco(principal) ? reminders.getIfAvailable() : null;
        if (service == null) {
            return Map.of();
        }
        try {
            long toRemind = service.operatorsToRemind();
            return toRemind > 0 ? Map.of(SHEETS_PATH, toRemind) : Map.of();
        } catch (RuntimeException unavailable) {
            // Il contatore è accessorio: se non si può calcolare, la pagina si apre senza.
            log.warn("Contatore delle schede da sollecitare non disponibile: {}", unavailable.toString());
            return Map.of();
        }
    }

    private static boolean isBanco(Principal principal) {
        return principal instanceof Authentication authentication
            && authentication.getAuthorities().stream().anyMatch(a -> "ROLE_OPERATORE_BANCO".equals(a.getAuthority()));
    }
}
