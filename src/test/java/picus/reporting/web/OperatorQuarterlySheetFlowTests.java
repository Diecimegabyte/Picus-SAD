package picus.reporting.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.UserRole;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.reporting.domain.OperatorContractLevel;
import picus.reporting.domain.OperatorContractType;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SubmissionStatus;

// Tolleranza ampia: il trimestre precedente resta entro la scadenza in qualunque giorno si eseguano i test,
// così il flusso verifica Mancante e Bozza; lo stato Scaduta è coperto con orologio fisso nei test dei servizi.
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:reporting-op-sheet-flow",
        "picus.reporting.submission-grace-days=400"})
@AutoConfigureMockMvc
@Transactional
class OperatorQuarterlySheetFlowTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private OperatorQuarterlySheetRepository repository;

    @Autowired
    private UserAccountRepository userAccounts;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    private RequestPostProcessor paidOperator() {
        return user("operatore-pagato-dal-banco").roles(UserRole.OPERATORE_PAGATO_DAL_BANCO.name());
    }

    private RequestPostProcessor secondPaidOperator() {
        if (!userAccounts.existsByUsername("operatore-pagato-2")) {
            userAccounts.save(new UserAccount(
                    "operatore-pagato-2",
                    "operatore-pagato-2@picus.example",
                    passwordEncoder.encode("picus-demo"),
                    Role.OPERATORE_PAGATO_DAL_BANCO,
                    null,
                    false));
        }
        return user("operatore-pagato-2").roles(UserRole.OPERATORE_PAGATO_DAL_BANCO.name());
    }

    private RequestPostProcessor optAlpha() {
        return user("operatore-opt").roles(UserRole.OPERATORE_OPT.name());
    }

    private RequestPostProcessor banco() {
        return user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name());
    }

    private RequestPostProcessor admin() {
        return user("amministratore-account").roles(UserRole.AMMINISTRATORE_ACCOUNT.name());
    }

    private static MockHttpServletRequestBuilder withCompleteSheetParams(
            MockHttpServletRequestBuilder builder,
            String quarter,
            String firstName,
            String hoursWorked) {
        return withCompleteSheetParams(
                builder, quarter, firstName, hoursWorked, "Raccordo con servizi sociali e consultorio.");
    }

    private static MockHttpServletRequestBuilder withCompleteSheetParams(
            MockHttpServletRequestBuilder builder,
            String quarter,
            String firstName,
            String hoursWorked,
            String serviceNetworkNotes) {
        return withCompleteSheetParams(builder, quarter, firstName, hoursWorked, serviceNetworkNotes, "2");
    }

    private static MockHttpServletRequestBuilder withCompleteSheetParams(
            MockHttpServletRequestBuilder builder,
            String quarter,
            String firstName,
            String hoursWorked,
            String serviceNetworkNotes,
            String ageOver65) {
        return builder
                .param("quarter", quarter)
                .param("firstName", firstName)
                .param("lastName", "Rossi")
                .param("taxCode", "RSSMRA85M01F839S")
                .param("operatorType", "ESTERNO_TERRITORIO")
                .param("contractType", "CO_CO_CO")
                .param("contractLevel", "D1")
                .param("hourlyGrossCost", "25.00")
                .param("hoursWorked", hoursWorked)
                .param("assistedHouseholdsCount", "8")
                .param("totalBeneficiariesCount", "12")
                .param("directAccessCount", "5")
                .param("count_DONNE", "7")
                .param("count_UOMINI", "5")
                .param("count_ETA_UNDER_18", "3")
                .param("count_ETA_18_29", "3")
                .param("count_ETA_30_64", "4")
                .param("count_ETA_OVER_65", ageOver65)
                .param("count_CITTADINI_PAESI_TERZI", "2")
                .param("count_STRANIERI_E_MINORANZE", "4")
                .param("count_SENZA_DIMORA", "2")
                .param("count_NUCLEI_SERVIZI_PUBBLICI", "6")
                .param("count_NUCLEI_SERVIZI_PRIVATI", "2")
                .param("networkNodes", "SERVIZI_SOCIALI_COMUNALI")
                .param("networkNodes", "ASL_SERVIZI_SANITARI")
                .param("serviceNetworkNotes", serviceNetworkNotes)
                .param("signatureAccepted", "true")
                .param("signatureName", firstName + " Rossi");
    }

    @Test
    void anonymousUserIsRedirectedToLogin() throws Exception {
        mvc.perform(get("/operatore/reporting/sheet"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/banco/reporting/sheets"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/banco/reporting/sheets/" + UUID.randomUUID()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void numbersWrittenAsTheBrowserAcceptsThemAreSaved() throws Exception {
        // Il browser accetta 25.500 con step="0.01" e 8.0 o 1e1 con step="1": il server li salva (#264).
        String quarter = ReportingQuarter.current().previous().code();
        UUID operatorId = userAccounts.findByUsernameOrEmail("operatore-pagato-dal-banco").orElseThrow().getId();
        mvc.perform(post("/operatore/reporting/sheet/draft")
                        .with(paidOperator())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("firstName", "Mario")
                        .param("hourlyGrossCost", "25.500")
                        .param("hoursWorked", "1e1")
                        .param("assistedHouseholdsCount", "8.0")
                        .param("totalBeneficiariesCount", "0".repeat(64) + "12")
                        .param("count_DONNE", "1e1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/operatore/reporting/sheet?quarter=" + quarter));

        OperatorSheetContent saved = repository
                .findByOperatorAccountIdAndQuarter(operatorId, ReportingQuarter.parse(quarter))
                .orElseThrow()
                .toContent();
        assertThat(saved.hourlyGrossCost()).isEqualByComparingTo("25.50");
        assertThat(saved.hoursWorked()).isEqualByComparingTo("10");
        assertThat(saved.assistedHouseholdsCount()).isEqualTo(8);
        assertThat(saved.totalBeneficiariesCount()).isEqualTo(12);
        assertThat(saved.categoryCounts()).containsEntry(RecipientCategory.DONNE, 10);

        // Restano rifiutati i valori che il browser blocca: tre cifre decimali significative e conteggi non interi.
        mvc.perform(post("/operatore/reporting/sheet/draft")
                        .with(paidOperator())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("hourlyGrossCost", "25.555"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("al massimo due cifre decimali")));
        mvc.perform(post("/operatore/reporting/sheet/draft")
                        .with(paidOperator())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("assistedHouseholdsCount", "8.5"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("numero intero valido")));
    }

    @Test
    void fullDraftSubmitIsolationAndBancoConsultationFlow() throws Exception {
        String quarter = ReportingQuarter.current().previous().code();
        RequestPostProcessor secondOp = secondPaidOperator();
        UUID op1Id = userAccounts.findByUsernameOrEmail("operatore-pagato-dal-banco").orElseThrow().getId();

        // 1. L'operatore salva una bozza parziale: visibile a sé, isolata per altro operatore, privata per il Banco.
        mvc.perform(post("/operatore/reporting/sheet/draft")
                        .with(paidOperator())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("firstName", "Mario")
                        .param("lastName", "Rossi")
                        .param("hoursWorked", "33.50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/operatore/reporting/sheet?quarter=" + quarter))
                .andExpect(flash().attribute("success", containsString("Bozza")));

        OperatorQuarterlySheet draftSheet = repository
                .findByOperatorAccountIdAndQuarter(op1Id, ReportingQuarter.parse(quarter))
                .orElseThrow();
        assertThat(draftSheet.getStatus()).isEqualTo(SubmissionStatus.DRAFT);

        // Isolamento tra due operatori pagati dal Banco (QS-04 / US-16)
        mvc.perform(get("/operatore/reporting/sheet").param("quarter", quarter).with(secondOp))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mancante")))
                .andExpect(content().string(not(containsString("33.50"))));

        // Il Banco vede "Bozza" nell'elenco ma non vede ore né il dettaglio (404 uniforme sulla bozza)
        mvc.perform(get("/banco/reporting/sheets").param("quarter", quarter).with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bozza")))
                .andExpect(content().string(not(containsString("33.50"))));
        mvc.perform(get("/banco/reporting/sheets/{id}", draftSheet.getId()).with(banco()))
                .andExpect(status().isNotFound());

        // 2. L'operatore firma e invia la scheda completa: diventa Inviata (sola lettura) e consultabile dal Banco.
        mvc.perform(withCompleteSheetParams(post("/operatore/reporting/sheet/submit"), quarter, "Mario", "40.00")
                        .with(paidOperator())
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/operatore/reporting/sheet?quarter=" + quarter))
                .andExpect(flash().attribute("success", containsString("firmata e inviata al Banco")));

        mvc.perform(get("/operatore/reporting/sheet").param("quarter", quarter).with(paidOperator()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Inviata")))
                .andExpect(content().string(containsString("RSSMRA85M01F839S")))
                .andExpect(content().string(not(containsString("Salva bozza"))));

        // Retry identico -> idempotente; retry modificato o bozza post-invio -> errore esplicito
        mvc.perform(withCompleteSheetParams(post("/operatore/reporting/sheet/submit"), quarter, "Mario", "40.00")
                        .with(paidOperator())
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("success", containsString("già inviata")));

        mvc.perform(withCompleteSheetParams(post("/operatore/reporting/sheet/submit"), quarter, "Mario", "99.00")
                        .with(paidOperator())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/operatore-quarterly-sheet"))
                .andExpect(content().string(containsString("già stata inviata e non può essere modificata")));

        mvc.perform(withCompleteSheetParams(post("/operatore/reporting/sheet/draft"), quarter, "Mario", "99.00")
                        .with(paidOperator())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/operatore-quarterly-sheet"))
                .andExpect(content().string(containsString("già stata inviata")));

        // 3. Anche il secondo operatore invia: il Banco vede entrambi gli invii, i totali aggregati e apre il dettaglio.
        mvc.perform(withCompleteSheetParams(post("/operatore/reporting/sheet/submit"), quarter, "Anna", "20.00")
                        .with(secondOp)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/banco/reporting/sheets").param("quarter", quarter).with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("60.00")))
                .andExpect(content().string(containsString("1500.00")))
                .andExpect(content().string(not(containsString("RSSMRA85M01F839S"))))
                .andExpect(content().string(not(containsString("Co.Co.Co."))))
                .andExpect(content().string(not(containsString("Livello D1"))))
                .andExpect(content().string(not(containsString("25.00"))))
                .andExpect(content().string(containsString("Apri scheda")));

        mvc.perform(get("/banco/reporting/sheets/{id}", draftSheet.getId()).with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("RSSMRA85M01F839S")))
                .andExpect(content().string(containsString("Servizi Sociali comunali")))
                .andExpect(content().string(containsString("Mario Rossi")));
    }

    @Test
    void enforcesRolesCsrfAndInputValidationWithoutServerError() throws Exception {
        // Solo OPERATORE_PAGATO_DAL_BANCO compila; OPT (inclusi volontari/personale), Banco e Admin ricevono 403
        mvc.perform(get("/operatore/reporting/sheet").with(optAlpha())).andExpect(status().isForbidden());
        mvc.perform(get("/operatore/reporting/sheet").with(banco())).andExpect(status().isForbidden());
        mvc.perform(get("/operatore/reporting/sheet").with(admin())).andExpect(status().isForbidden());
        mvc.perform(post("/operatore/reporting/sheet/draft").with(optAlpha()).with(csrf()).param("quarter", "2026-Q3"))
                .andExpect(status().isForbidden());

        // Solo OPERATORE_BANCO consulta il riepilogo e il dettaglio delle schede
        mvc.perform(get("/banco/reporting/sheets").with(paidOperator())).andExpect(status().isForbidden());
        mvc.perform(get("/banco/reporting/sheets").with(optAlpha())).andExpect(status().isForbidden());
        mvc.perform(get("/banco/reporting/sheets").with(admin())).andExpect(status().isForbidden());
        mvc.perform(get("/banco/reporting/sheets/" + UUID.randomUUID()).with(paidOperator()))
                .andExpect(status().isForbidden());

        // CSRF obbligatorio
        mvc.perform(post("/operatore/reporting/sheet/draft").with(paidOperator()).param("quarter", "2026-Q4"))
                .andExpect(status().isForbidden());

        // Trimestre non valido -> 400 controllato
        mvc.perform(get("/operatore/reporting/sheet").param("quarter", "invalid").with(paidOperator()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/banco/reporting/sheets").param("quarter", "invalid").with(banco()))
                .andExpect(status().isBadRequest());

        // Trimestre in corso: bozza abilitata, invio definitivo nascosto e bloccato lato server
        String currentQuarter = ReportingQuarter.current().code();
        mvc.perform(get("/operatore/reporting/sheet").param("quarter", currentQuarter).with(paidOperator()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Salva bozza")))
                .andExpect(content().string(containsString("ancora in corso")))
                .andExpect(content().string(not(containsString("Firma e invia al Banco"))));

        mvc.perform(withCompleteSheetParams(post("/operatore/reporting/sheet/submit"), currentQuarter, "Mario", "10.00")
                        .with(paidOperator())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/operatore-quarterly-sheet"))
                .andExpect(content().string(containsString("non è ancora chiuso")));

        // Trimestre futuro: né bozza né invio
        mvc.perform(post("/operatore/reporting/sheet/draft")
                        .with(paidOperator())
                        .with(csrf())
                        .param("quarter", "2099-Q4")
                        .param("firstName", "Mario"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/operatore-quarterly-sheet"))
                .andExpect(content().string(containsString("trimestre futuro")));

        // Errori di formato / campi mancanti su submit -> ri-rendering pulito con valori preservati (mai HTTP 500)
        mvc.perform(post("/operatore/reporting/sheet/draft")
                        .with(paidOperator())
                        .with(csrf())
                        .param("quarter", currentQuarter)
                        .param("firstName", "Mario")
                        .param("hourlyGrossCost", "abc")
                        .param("count_DONNE", "-2"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/operatore-quarterly-sheet"))
                .andExpect(content().string(containsString("numero valido")))
                .andExpect(content().string(containsString("compreso tra 0 e")))
                .andExpect(content().string(containsString("value=\"Mario\"")));

        // Notazione esponenziale enorme su decimali: valida per il browser (#264), fuori intervallo per il dominio,
        // senza calcolare il numero (niente OOM, mai HTTP 500)
        mvc.perform(post("/operatore/reporting/sheet/draft")
                        .with(paidOperator())
                        .with(csrf())
                        .param("quarter", currentQuarter)
                        .param("hourlyGrossCost", "1E999999999"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/operatore-quarterly-sheet"))
                .andExpect(content().string(containsString("compreso tra 0 e")));

        // QS-03: codice fiscale fittizio o recapito email nelle note sulla rete dei servizi -> rifiutato in bozza
        // e all'invio (#174: anche parte locale tra virgolette e indirizzo IP letterale)
        for (String identifyingNotes : List.of("Raccordo per assistito RSSMRA80A01H501U.",
                "Raccordo per assistito, recapito \"nome cognome\"@example.org.",
                "Raccordo per assistito, recapito nome@[192.0.2.1].",
                "Raccordo per assistito, recapito nome@[IPv6:2001:db8::1].")) {
            mvc.perform(post("/operatore/reporting/sheet/draft")
                            .with(paidOperator())
                            .with(csrf())
                            .param("quarter", currentQuarter)
                            .param("serviceNetworkNotes", identifyingNotes))
                    .andExpect(status().isOk())
                    .andExpect(view().name("reporting/operatore-quarterly-sheet"))
                    .andExpect(content().string(containsString("QS-03")));
        }

        String closedQuarter = ReportingQuarter.current().previous().code();
        mvc.perform(withCompleteSheetParams(
                        post("/operatore/reporting/sheet/submit"),
                        closedQuarter,
                        "Mario",
                        "10.00",
                        "Raccordo per assistito RSSMRA80A01H501U.")
                        .with(paidOperator())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/operatore-quarterly-sheet"))
                .andExpect(content().string(containsString("QS-03")));

        // Quadratura Età non rispettata all'invio -> ri-rendering pulito con errore di validazione
        mvc.perform(withCompleteSheetParams(
                        post("/operatore/reporting/sheet/submit"),
                        closedQuarter,
                        "Mario",
                        "10.00",
                        "Raccordo con servizi sociali e consultorio.",
                        "1")
                        .with(paidOperator())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/operatore-quarterly-sheet"))
                .andExpect(content().string(containsString("fasce d&#39;età")));

        // Codice fiscale con omocodia valido -> salvataggio bozza accettato
        mvc.perform(post("/operatore/reporting/sheet/draft")
                        .with(paidOperator())
                        .with(csrf())
                        .param("quarter", currentQuarter)
                        .param("taxCode", "RSSMRA85M0MF83VZ"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("success", containsString("Bozza")));
    }

    @Test
    void contractAndLevelTravelAsCodesAndAreShownAsLabels() throws Exception {
        String quarter = ReportingQuarter.current().code();
        UUID operatorId = userAccounts.findByUsernameOrEmail("operatore-pagato-dal-banco").orElseThrow().getId();

        // Scelte vuote in bozza: ammesse.
        mvc.perform(post("/operatore/reporting/sheet/draft").with(paidOperator()).with(csrf())
                        .param("quarter", quarter).param("contractType", "").param("contractLevel", ""))
                .andExpect(status().is3xxRedirection());

        // Il form invia il codice; la scheda salva l'enum e, riletta dal database, mostra l'etichetta.
        mvc.perform(post("/operatore/reporting/sheet/draft").with(paidOperator()).with(csrf())
                        .param("quarter", quarter).param("contractType", "CO_CO_CO").param("contractLevel", "D1"))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        entityManager.clear();
        OperatorQuarterlySheet saved = repository
                .findByOperatorAccountIdAndQuarter(operatorId, ReportingQuarter.parse(quarter)).orElseThrow();
        assertThat(saved.getContractType()).isEqualTo(OperatorContractType.CO_CO_CO);
        assertThat(saved.getContractLevel()).isEqualTo(OperatorContractLevel.D1);
        mvc.perform(get("/operatore/reporting/sheet").param("quarter", quarter).with(paidOperator()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"CO_CO_CO\" selected=\"selected\"")))
                .andExpect(content().string(containsString("Contratto Co.Co.Co.")))
                .andExpect(content().string(containsString("value=\"D1\" selected=\"selected\"")));

        // Un codice sconosciuto (anche la vecchia etichetta) viene rifiutato senza errore del server.
        mvc.perform(post("/operatore/reporting/sheet/draft").with(paidOperator()).with(csrf())
                        .param("quarter", quarter).param("contractType", "Contratto Co.Co.Co.").param("contractLevel", "C1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Scegli una tipologia contrattuale tra quelle della scheda.")))
                .andExpect(content().string(containsString("Scegli un&#39;area o livello tra quelli della scheda.")));
    }
}
