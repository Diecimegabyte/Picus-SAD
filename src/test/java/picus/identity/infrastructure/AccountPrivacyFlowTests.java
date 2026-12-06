package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.RecipientKind;
import picus.identity.domain.OperatorProfileRepository;
import picus.identity.domain.OperatorType;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.reporting.application.OperatorQuarterlySheetService;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.ReportingQuarter;

@SpringBootTest
@AutoConfigureMockMvc
class AccountPrivacyFlowTests {

    @Autowired MockMvc mvc;
    @Autowired UserAccountRepository userAccounts;
    @Autowired OperatorProfileRepository operatorProfiles;
    @Autowired OperatorQuarterlySheetRepository sheets;
    @Autowired OperatorQuarterlySheetService sheetService;
    @Autowired CommunicationRecipientRepository communicationRecipients;
    @Autowired TransactionTemplate tx;

    @Test
    void exportReturnsStructuredJsonAndCsvWithoutPasswordHash() throws Exception {
        String adminUsername = ensureAdminUsername();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String username = "op-export-" + suffix;
        String email = username + "@example.org";
        UUID accountId = createOperatorViaAdmin(adminUsername, username, email, "Lucia Verdi", "0811234567");

        ReportingQuarter closedQuarter = sheetService.currentQuarter().previous();
        OperatorQuarterlySheet sheet = OperatorQuarterlySheet.draft(
                accountId,
                closedQuarter,
                sampleSheetContent("Lucia", "Verdi", "VRDLCU85M41F839Z"),
                accountId,
                Instant.now(),
                LocalDate.now());
        sheets.save(sheet);

        MvcResult jsonResult = mvc.perform(get("/admin/accounts/" + accountId + "/export")
                        .param("format", "json")
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment;")))
                .andExpect(header().string("Content-Disposition",
                        containsString("picus-account-" + accountId + ".json")))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn();

        String json = jsonResult.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(json)
                .contains(username)
                .contains(email)
                .contains("Lucia Verdi")
                .contains("VRDLCU85M41F839Z")
                .contains("reporting_sheets")
                .doesNotContain("passwordHash")
                .doesNotContain("PasswordSicura123!")
                .doesNotContain("$2a$");

        MvcResult csvResult = mvc.perform(get("/admin/accounts/" + accountId + "/export")
                        .param("format", "csv")
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment;")))
                .andExpect(header().string("Content-Disposition",
                        containsString("picus-account-" + accountId + ".csv")))
                .andReturn();

        String csv = csvResult.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(csv)
                .startsWith("sezione,indice_record,campo,valore\n")
                .contains("account,0,username," + username)
                .contains("reporting_sheets,1,taxCode,VRDLCU85M41F839Z")
                .doesNotContain("PasswordSicura123!");

        mvc.perform(get("/admin/accounts/" + accountId + "/export")
                        .param("format", "xml")
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anonymizeRequiresRevokedAccountAndPreservesSubmittedAggregates() throws Exception {
        String adminUsername = ensureAdminUsername();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String username = "op-anon-" + suffix;
        UUID accountId = createOperatorViaAdmin(
                adminUsername, username, username + "@example.org", "Marco Neri", "0817654321");

        ReportingQuarter currentQuarter = sheetService.currentQuarter();
        ReportingQuarter closedQuarter = currentQuarter.previous();

        // Scheda inviata su trimestre chiuso: deve restare nei conteggi aggregati ma senza dati anagrafici.
        OperatorQuarterlySheet submittedSheet = OperatorQuarterlySheet.draft(
                accountId,
                closedQuarter,
                sampleSheetContent("Marco", "Neri", "NREMRC82C15F839W"),
                accountId,
                Instant.now(),
                LocalDate.now());
        submittedSheet.submit(
                sampleSheetContent("Marco", "Neri", "NREMRC82C15F839W"),
                accountId,
                Instant.now(),
                LocalDate.now());
        sheets.save(submittedSheet);

        // Scheda in bozza sul trimestre corrente: deve essere eliminata fisicamente.
        OperatorQuarterlySheet draftSheet = OperatorQuarterlySheet.draft(
                accountId,
                currentQuarter,
                sampleSheetContent("Marco", "Neri", "NREMRC82C15F839W"),
                accountId,
                Instant.now(),
                LocalDate.now());
        sheets.save(draftSheet);

        // Ricevuta di lettura comunicazione: deve conservare apertura/conferma ma mascherare il nome.
        RecipientKind accountKind = Arrays.stream(RecipientKind.values())
                .filter(k -> !"OPT".equals(k.name()))
                .findFirst()
                .orElseThrow();
        UUID commId = UUID.randomUUID();
        CommunicationRecipient receipt = new CommunicationRecipient(commId, accountKind, accountId, "Marco Neri");
        communicationRecipients.save(receipt);
        Instant openedAt = Instant.now();
        tx.executeWithoutResult(status -> communicationRecipients.markOpened(receipt.getId(), openedAt, accountId));

        // 1. Tentativo di anonimizzazione su account ancora attivo -> bloccato con messaggio di errore.
        mvc.perform(post("/admin/accounts/" + accountId + "/anonymize")
                        .with(csrf())
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("error"));
        assertThat(userAccounts.findById(accountId).orElseThrow().isAnonymized()).isFalse();

        // 2. Revoca dell'account e successiva anonimizzazione -> eseguita con successo.
        mvc.perform(post("/admin/accounts/" + accountId + "/revoke")
                        .with(csrf())
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"));

        mvc.perform(post("/admin/accounts/" + accountId + "/anonymize")
                        .with(csrf())
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("anonymized"));

        UserAccount anonymizedAccount = userAccounts.findById(accountId).orElseThrow();
        assertThat(anonymizedAccount.isActive()).isFalse();
        assertThat(anonymizedAccount.isAnonymized()).isTrue();
        assertThat(anonymizedAccount.getUsername()).isEqualTo("anonimo-" + accountId);
        assertThat(anonymizedAccount.getEmail()).isEqualTo("anonimo-" + accountId + "@anonimizzato.local");
        assertThat(operatorProfiles.findById(accountId)).isEmpty();

        // La bozza è stata eliminata, mentre la scheda inviata mantiene i totali senza PII.
        assertThat(sheets.findById(draftSheet.getId())).isEmpty();
        OperatorQuarterlySheet persistedSubmitted = sheets.findById(submittedSheet.getId()).orElseThrow();
        assertThat(persistedSubmitted.getFirstName()).isNull();
        assertThat(persistedSubmitted.getLastName()).isNull();
        assertThat(persistedSubmitted.getTaxCode()).isNull();
        assertThat(persistedSubmitted.getBirthPlace()).isNull();
        assertThat(persistedSubmitted.getBirthDate()).isNull();
        assertThat(persistedSubmitted.getServiceNetworkNotes()).isNull();
        assertThat(persistedSubmitted.getSignatureName()).isNull();
        assertThat(persistedSubmitted.getHoursWorked()).isEqualByComparingTo("40.00");
        assertThat(persistedSubmitted.getTotalBeneficiariesCount()).isEqualTo(12);

        // La ricevuta di lettura mantiene il timestamp ma maschera il nome.
        CommunicationRecipient persistedReceipt = communicationRecipients.findById(receipt.getId()).orElseThrow();
        assertThat(persistedReceipt.getDisplayName()).isEqualTo("Account anonimizzato");
        assertThat(persistedReceipt.getOpenedAt()).isNotNull();

        // 3. Seconda anonimizzazione sullo stesso account -> bloccata.
        mvc.perform(post("/admin/accounts/" + accountId + "/anonymize")
                        .with(csrf())
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void bancoCanRectifyPersonalDataOnSubmittedSheetWithoutAlteringTotals() throws Exception {
        String adminUsername = ensureAdminUsername();
        String bancoUsername = ensureBancoUsername();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String username = "op-rectify-" + suffix;
        UUID accountId = createOperatorViaAdmin(
                adminUsername, username, username + "@example.org", "Elena Gialli", "0819988776");

        ReportingQuarter closedQuarter = sheetService.currentQuarter().previous().previous();
        OperatorQuarterlySheet sheet = OperatorQuarterlySheet.draft(
                accountId,
                closedQuarter,
                sampleSheetContent("Elena", "Gialli", "GLLLNE90A41F839P"),
                accountId,
                Instant.now(),
                LocalDate.now());
        sheet.submit(
                sampleSheetContent("Elena", "Gialli", "GLLLNE90A41F839P"),
                accountId,
                Instant.now(),
                LocalDate.now());
        sheets.save(sheet);

        // Codice fiscale non valido -> rifiutato con rectifyError senza alterare la scheda.
        mvc.perform(post("/banco/reporting/sheets/" + sheet.getId() + "/rectify")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("firstName", "Elena Maria")
                        .param("lastName", "Gialli")
                        .param("birthPlace", "Salerno")
                        .param("birthDate", "1990-01-01")
                        .param("taxCode", "CF_NON_VALIDO")
                        .with(user(bancoUsername).roles("OPERATORE_BANCO")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/banco/reporting/sheets/" + sheet.getId()))
                .andExpect(flash().attributeExists("rectifyError"));

        // Rettifica valida -> aggiorna solo i dati anagrafici lasciando intatti ore e destinatari.
        mvc.perform(post("/banco/reporting/sheets/" + sheet.getId() + "/rectify")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("firstName", "Elena Maria")
                        .param("lastName", "Gialli-Rossi")
                        .param("birthPlace", "Salerno")
                        .param("birthDate", "1990-01-01")
                        .param("taxCode", "GLLLMR90A41H703X")
                        .with(user(bancoUsername).roles("OPERATORE_BANCO")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/banco/reporting/sheets/" + sheet.getId()))
                .andExpect(flash().attribute("rectified", true));

        OperatorQuarterlySheet rectified = sheets.findById(sheet.getId()).orElseThrow();
        assertThat(rectified.getFirstName()).isEqualTo("Elena Maria");
        assertThat(rectified.getLastName()).isEqualTo("Gialli-Rossi");
        assertThat(rectified.getBirthPlace()).isEqualTo("Salerno");
        assertThat(rectified.getTaxCode()).isEqualTo("GLLLMR90A41H703X");
        assertThat(rectified.getHoursWorked()).isEqualByComparingTo("40.00");
        assertThat(rectified.getTotalBeneficiariesCount()).isEqualTo(12);
    }

    private String ensureAdminUsername() {
        return userAccounts.findByRoleInOrderByUsernameAsc(Set.of(Role.AMMINISTRATORE_ACCOUNT)).stream()
                .filter(UserAccount::isActive)
                .map(UserAccount::getUsername)
                .findFirst()
                .orElseGet(() -> userAccounts.save(new UserAccount(
                        "admin-privacy-test",
                        "admin-privacy-test@example.org",
                        "{noop}test",
                        Role.AMMINISTRATORE_ACCOUNT,
                        null,
                        false)).getUsername());
    }

    private String ensureBancoUsername() {
        return userAccounts.findByRoleInOrderByUsernameAsc(Set.of(Role.OPERATORE_BANCO)).stream()
                .filter(UserAccount::isActive)
                .map(UserAccount::getUsername)
                .findFirst()
                .orElseGet(() -> userAccounts.save(new UserAccount(
                        "banco-privacy-test",
                        "banco-privacy-test@example.org",
                        "{noop}test",
                        Role.OPERATORE_BANCO,
                        null,
                        false)).getUsername());
    }

    private UUID createOperatorViaAdmin(String adminUsername, String username, String email,
                                        String fullName, String phone) throws Exception {
        mvc.perform(post("/admin/accounts/operator")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", username)
                        .param("email", email)
                        .param("initialPassword", "PasswordSicura123!")
                        .param("confirmPassword", "PasswordSicura123!")
                        .param("type", OperatorType.INTERNO.name())
                        .param("fullName", fullName)
                        .param("phone", phone)
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"));
        return userAccounts.findByUsernameOrEmail(username).orElseThrow().getId();
    }

    private static OperatorSheetContent sampleSheetContent(String firstName, String lastName, String taxCode) {
        Map<RecipientCategory, Integer> counts = new EnumMap<>(RecipientCategory.class);
        RecipientCategory genderCategory = Arrays.stream(RecipientCategory.values())
                .filter(c -> c.getGroup() == RecipientCategory.Group.GENERE)
                .findFirst()
                .orElseThrow();
        RecipientCategory ageCategory = Arrays.stream(RecipientCategory.values())
                .filter(c -> c.getGroup() == RecipientCategory.Group.ETA)
                .findFirst()
                .orElseThrow();
        counts.put(genderCategory, 12);
        counts.put(ageCategory, 12);

        return new OperatorSheetContent(
                firstName,
                lastName,
                "Napoli",
                LocalDate.of(1985, 5, 1),
                taxCode,
                OperatorEmploymentType.INTERNO,
                "Tempo indeterminato",
                "Livello 3",
                new BigDecimal("22.50"),
                new BigDecimal("40.00"),
                5,
                12,
                2,
                counts,
                Set.of(),
                "Raccordo con servizi sociali territoriali",
                true,
                firstName + " " + lastName);
    }
}