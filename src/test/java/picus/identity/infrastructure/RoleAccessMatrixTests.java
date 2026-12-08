package picus.identity.infrastructure;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import picus.identity.api.UserRole;

@SpringBootTest
@AutoConfigureMockMvc
class RoleAccessMatrixTests {
    @Autowired MockMvc mvc;

    static Stream<Arguments> matrix() {
        return Stream.of(UserRole.values()).flatMap(role -> Stream.of(
                Arguments.of(role, "/opt", role == UserRole.OPERATORE_OPT),
                Arguments.of(role, "/banco", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/operatore", role == UserRole.OPERATORE_PAGATO_DAL_BANCO),
                Arguments.of(role, "/admin", role == UserRole.AMMINISTRATORE_ACCOUNT),
                Arguments.of(role, "/opt/history", role == UserRole.OPERATORE_OPT),
                Arguments.of(role, "/opt/appointments", role == UserRole.OPERATORE_OPT),
                Arguments.of(role, "/operatore/appointments", role == UserRole.OPERATORE_PAGATO_DAL_BANCO),
                // US-42: appuntamenti da fissare del Banco e notifiche dell'operatore.
                Arguments.of(role, "/banco/appointments", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/operatore/notifications", role == UserRole.OPERATORE_PAGATO_DAL_BANCO),
                Arguments.of(role, "/banco/history", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/banco/operators", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/banco/operators/new", role == UserRole.OPERATORE_BANCO),
                // ADR-010 §4: ogni percorso del modulo communications con tutti i ruoli.
                Arguments.of(role, "/banco/communications", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/banco/recipient-groups", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/communications", role == UserRole.OPERATORE_OPT || role == UserRole.OPERATORE_PAGATO_DAL_BANCO),
                // ADR-011 / US-21 & US-15: Sezione 1 OPT e schede trimestrali operatori.
                Arguments.of(role, "/opt/reporting/section-one", role == UserRole.OPERATORE_OPT),
                Arguments.of(role, "/banco/reporting/section-one", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/operatore/reporting/sheet", role == UserRole.OPERATORE_PAGATO_DAL_BANCO),
                Arguments.of(role, "/banco/reporting/sheets", role == UserRole.OPERATORE_BANCO),
                // US-17: riepilogo trimestrale per il portale e download CSV.
                Arguments.of(role, "/banco/reporting/summary", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/banco/reporting/summary/export/opt.csv", role == UserRole.OPERATORE_BANCO),
                // US-33: CSV degli elenchi del Banco.
                Arguments.of(role, "/banco/requests/export.csv", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/banco/requests/closed/export.csv?esito=accettate", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/banco/offered-measures/export.csv", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/banco/reporting/sheets/export.csv", role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/operatore/history", role == UserRole.OPERATORE_PAGATO_DAL_BANCO)));
    }

    @ParameterizedTest(name = "{0} -> {1}: consentito={2}")
    @MethodSource("matrix")
    void eachRoleCanOpenOnlyItsOwnArea(UserRole role, String path, boolean allowed) throws Exception {
        mvc.perform(get(path).with(user(demoAccountOf(role)).roles(role.name())))
                .andExpect(allowed ? status().isOk() : status().isForbidden());
    }

    /**
     * Pagine dell'appuntamento su una richiesta che non esiste: il ruolo giusto arriva al caso d'uso (404). Le pagine
     * «Fissa» dell'erogatore non esistono più (US-42): rispondono 404 al suo ruolo e 403 agli altri.
     */
    static Stream<Arguments> appointmentRoutes() {
        String request = "/00000000-0000-0000-0000-0000000000aa";
        String proposal = "/00000000-0000-0000-0000-0000000000bb";
        return Stream.of(UserRole.values()).flatMap(role -> Stream.of(
                Arguments.of(role, "/opt/assigned" + request + "/appointment", role == UserRole.OPERATORE_OPT),
                Arguments.of(role, "/opt/assigned" + request, role == UserRole.OPERATORE_OPT),
                Arguments.of(role, "/operatore/assigned" + request, role == UserRole.OPERATORE_PAGATO_DAL_BANCO),
                Arguments.of(role, "/operatore/assigned" + request + "/appointment", role == UserRole.OPERATORE_PAGATO_DAL_BANCO),
                Arguments.of(role, "/banco/requests" + request + "/accept?proposalId=" + proposal.substring(1), role == UserRole.OPERATORE_BANCO),
                Arguments.of(role, "/banco/requests" + request + "/appointment", role == UserRole.OPERATORE_BANCO)));
    }

    @ParameterizedTest(name = "{0} -> {1}: consentito={2}")
    @MethodSource("appointmentRoutes")
    void appointmentPagesAreOpenOnlyToTheirRole(UserRole role, String path, boolean allowed) throws Exception {
        mvc.perform(get(path).with(user(demoAccountOf(role)).roles(role.name())))
                .andExpect(allowed ? status().isNotFound() : status().isForbidden());
    }

    /** Endpoint GDPR (#175): accessibili solo ai ruoli titolari del caso d'uso. */
    @ParameterizedTest
    @EnumSource(UserRole.class)
    void gdprEndpointsAreProtectedByRole(UserRole role) throws Exception {
        String missingId = "00000000-0000-0000-0000-0000000000cc";
        boolean isAdmin = role == UserRole.AMMINISTRATORE_ACCOUNT;
        boolean isBanco = role == UserRole.OPERATORE_BANCO;

        mvc.perform(get("/admin/accounts/" + missingId + "/export")
                        .param("format", "json")
                        .with(user(demoAccountOf(role)).roles(role.name())))
                .andExpect(isAdmin ? status().isNotFound() : status().isForbidden());

        mvc.perform(post("/admin/accounts/" + missingId + "/anonymize")
                        .with(csrf())
                        .with(user(demoAccountOf(role)).roles(role.name())))
                .andExpect(isAdmin ? status().isNotFound() : status().isForbidden());

        mvc.perform(post("/banco/reporting/sheets/" + missingId + "/rectify")
                        .with(csrf())
                        .param("firstName", "Mario")
                        .param("lastName", "Rossi")
                        .param("birthPlace", "Napoli")
                        .param("birthDate", "1985-05-01")
                        .param("taxCode", "RSSMRA85E01F839K")
                        .with(user(demoAccountOf(role)).roles(role.name())))
                .andExpect(isBanco ? status().is3xxRedirection() : status().isForbidden());
    }

    /** Le aree che leggono dati caricano l'account dal database: serve un account demo reale. */
    private static String demoAccountOf(UserRole role) {
        return switch (role) {
            case OPERATORE_OPT -> "operatore-opt";
            case OPERATORE_BANCO -> "operatore-banco";
            case OPERATORE_PAGATO_DAL_BANCO -> "operatore-pagato-dal-banco";
            case AMMINISTRATORE_ACCOUNT -> "utente";
        };
    }

    @ParameterizedTest
    @EnumSource(UserRole.class)
    void homeLinksToTheAreaOfEachRole(UserRole role) throws Exception {
        mvc.perform(get("/").with(user("utente").roles(role.name())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(areaOf(role)));
    }

    @ParameterizedTest
    @EnumSource(UserRole.class)
    void changePasswordPageIsOpenToEveryRole(UserRole role) throws Exception {
        mvc.perform(get("/account/password").with(user("utente").roles(role.name())))
                .andExpect(status().isOk());
    }

    @Test
    void loginPageIsPublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    void stylesheetAndFontsArePublic() throws Exception {
        mvc.perform(get("/css/picus.css")).andExpect(status().isOk());
        mvc.perform(get("/fonts/poppins-latin-800-normal.woff2")).andExpect(status().isOk());
        mvc.perform(get("/img/campania-solidale.webp")).andExpect(status().isOk());
        mvc.perform(get("/js/confirm.js")).andExpect(status().isOk());
    }

    @Test
    void stylesheetIsServedWhilePasswordChangeIsRequired() throws Exception {
        mvc.perform(get("/css/picus.css").with(user("utente").authorities(
                        new SimpleGrantedAuthority("ROLE_OPERATORE_OPT"),
                        new SimpleGrantedAuthority(PasswordChangeRequiredFilter.AUTHORITY))))
                .andExpect(status().isOk());
    }

    @Test
    void privacyPageStaysReadableWhilePasswordChangeIsRequired() throws Exception {
        var mustChange = user("utente").authorities(
                new SimpleGrantedAuthority("ROLE_OPERATORE_PAGATO_DAL_BANCO"),
                new SimpleGrantedAuthority(PasswordChangeRequiredFilter.AUTHORITY));
        mvc.perform(get("/privacy").with(mustChange)).andExpect(status().isOk());
        // Le altre pagine continuano a portare al cambio password.
        mvc.perform(get("/benvenuto").with(mustChange)).andExpect(redirectedUrl("/account/password"));
    }

    @Test
    void headerMarksTheMostSpecificMenuEntryAsCurrent() throws Exception {
        mvc.perform(get("/opt/requests/new").with(user("operatore-opt").roles("OPERATORE_OPT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/opt/requests/new\" aria-current=\"page\"")))
                .andExpect(content().string(not(containsString("href=\"/opt/requests\" aria-current=\"page\""))));
    }

    private static String areaOf(UserRole role) {
        return switch (role) {
            case OPERATORE_OPT -> "/opt";
            case OPERATORE_BANCO -> "/banco";
            case OPERATORE_PAGATO_DAL_BANCO -> "/operatore";
            case AMMINISTRATORE_ACCOUNT -> "/admin";
        };
    }

    @Test
    void anonymousUserMustLogIn() throws Exception {
        for (String path : new String[]{"/opt", "/banco", "/operatore", "/admin"}) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrlPattern("**/login"));
        }
    }

    @Test
    void paidOperatorCannotListRequestsUntilAddressedProposalsExist() throws Exception {
        for (String path : new String[]{"/operatore/tasks", "/operatore/completed", "/operatore/requests"}) {
            mvc.perform(get(path).with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get("/operatore").with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Nessuna proposta in attesa")))
                .andExpect(content().string(not(containsString("IN_LAVORAZIONE"))));
    }

    @Test
    void optDeskShowsTheOwnRequestsAndTheShortcuts() throws Exception {
        mvc.perform(get("/opt").with(user("operatore-opt").roles("OPERATORE_OPT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Le tue richieste")))
                .andExpect(content().string(containsString("Notifiche degli esiti")));
    }
}