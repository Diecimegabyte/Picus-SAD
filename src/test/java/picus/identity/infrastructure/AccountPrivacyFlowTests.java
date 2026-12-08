package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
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
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.RecipientKind;
import picus.identity.domain.OperatorProfileRepository;
import picus.identity.domain.OperatorType;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderView;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderKind;
import picus.providers.domain.ProviderRepository;
import picus.reporting.application.OperatorQuarterlySheetService;
import picus.reporting.domain.OperatorContractLevel;
import picus.reporting.domain.OperatorContractType;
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
    @Autowired ProviderRepository providers;
    @Autowired ProviderQueryService providerQueries;
    @Autowired TransactionTemplate tx;

    @Test
    void exportReturnsStructuredJsonAndCsvWithoutPasswordHashAndNeutralizesCsvFormulas() throws Exception {
        String adminUsername = ensureAdminUsername();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String username = "op-export-" + suffix;
        String email = username + "@example.org";
        UUID accountId = createOperatorViaAdmin(adminUsername, username, email, "Lucia Verdi", "0811234567");

        ReportingQuarter closedQuarter = sheetService.currentQuarter().previous();
        OperatorSheetContent contentWithSpecialChars = new OperatorSheetContent(
                "=1+1",
                "+SUM(A1:A2)",
                "VRDLCU85M41F839I",
                OperatorEmploymentType.INTERNO,
                OperatorContractType.FULL_TIME_INDETERMINATO,
                OperatorContractLevel.D1,
                new BigDecimal("22.50"),
                new BigDecimal("40.00"),
                5,
                12,
                2,
                defaultCategoryCounts(),
                Set.of(),
                "Riga 1\nRiga 2",
                true,
                "@Lucia \"Verdi\"");

        OperatorQuarterlySheet sheet = OperatorQuarterlySheet.draft(
                accountId,
                closedQuarter,
                contentWithSpecialChars,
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
                .contains("VRDLCU85M41F839I")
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
                .contains("reporting_sheets,1,firstName,'=1+1\n")
                .contains("reporting_sheets,1,lastName,'+SUM(A1:A2)\n")
                .contains("reporting_sheets,1,contractType,FULL_TIME_INDETERMINATO\n")
                .contains("reporting_sheets,1,contractLevel,D1\n")
                .contains("reporting_sheets,1,serviceNetworkNotes,\"Riga 1\nRiga 2\"\n")
                .contains("reporting_sheets,1,signatureName,\"'@Lucia \"\"Verdi\"\"\"\n")
                .contains("reporting_sheets,1,taxCode,VRDLCU85M41F839I")
                .doesNotContain("PasswordSicura123!");

        mvc.perform(get("/admin/accounts/" + accountId + "/export")
                        .param("format", "xml")
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anonymizeRequiresRevokedAccountPreservesAggregatesAnonymizesProviderAndBlocksRectification()
            throws Exception {
        String adminUsername = ensureAdminUsername();
        String bancoUsername = ensureBancoUsername();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String username = "op-anon-" + suffix;
        UUID accountId = createOperatorViaAdmin(
                adminUsername, username, username + "@example.org", "Marco Neri", "0817654321");

        // Profilo erogatore collegato all'operatore nel modulo providers.
        UUID providerId = UUID.randomUUID();
        Provider provider = new Provider(
                providerId,
                "Marco Neri",
                ProviderKind.OPERATORE_PAGATO_DAL_BANCO,
                "Napoli",
                Set.of(UUID.randomUUID()),
                null,
                accountId);
        providers.save(provider);

        ReportingQuarter currentQuarter = sheetService.currentQuarter();
        ReportingQuarter closedQuarter = currentQuarter.previous();

        // Scheda inviata su trimestre chiuso: deve restare nei conteggi aggregati ma senza dati anagrafici.
        OperatorQuarterlySheet submittedSheet = OperatorQuarterlySheet.draft(
                accountId,
                closedQuarter,
                sampleSheetContent("Marco", "Neri", "NREMRC82C15F839A"),
                accountId,
                Instant.now(),
                LocalDate.now());
        submittedSheet.submit(
                sampleSheetContent("Marco", "Neri", "NREMRC82C15F839A"),
                accountId,
                Instant.now(),
                LocalDate.now());
        sheets.save(submittedSheet);

        // Scheda in bozza sul trimestre corrente: deve essere eliminata fisicamente.
        OperatorQuarterlySheet draftSheet = OperatorQuarterlySheet.draft(
                accountId,
                currentQuarter,
                sampleSheetContent("Marco", "Neri", "NREMRC82C15F839A"),
                accountId,
                Instant.now(),
                LocalDate.now());
        sheets.save(draftSheet);

        // Ricevuta di lettura comunicazione: deve conservare apertura/conferma ma mascherare il nome.
        RecipientKind accountKind = Arrays.stream(RecipientKind.values())
                .filter(k -> k != RecipientKind.OPT)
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

        // Il modulo providers non espone più il nominativo dell'operatore ma preserva l'ID dell'erogatore.
        ProviderView providerView = providerQueries.findById(providerId).orElseThrow();
        assertThat(providerView.displayName()).isEqualTo("Account anonimizzato");
        assertThat(providerView.displayName()).doesNotContain("Marco Neri");

        // La bozza è stata eliminata, mentre la scheda inviata mantiene i totali senza PII.
        assertThat(sheets.findById(draftSheet.getId())).isEmpty();
        OperatorQuarterlySheet persistedSubmitted = sheets.findById(submittedSheet.getId()).orElseThrow();
        assertThat(persistedSubmitted.isAnonymized()).isTrue();
        assertThat(persistedSubmitted.getFirstName()).isNull();
        assertThat(persistedSubmitted.getLastName()).isNull();
        assertThat(persistedSubmitted.getTaxCode()).isNull();
        assertThat(persistedSubmitted.getServiceNetworkNotes()).isNull();
        assertThat(persistedSubmitted.getSignatureName()).isNull();
        assertThat(persistedSubmitted.getHoursWorked()).isEqualByComparingTo("40.00");
        assertThat(persistedSubmitted.getTotalBeneficiariesCount()).isEqualTo(12);

        // La pagina dettaglio del Banco non mostra il form di rettifica su scheda anonimizzata.
        mvc.perform(get("/banco/reporting/sheets/" + submittedSheet.getId())
                        .with(user(bancoUsername).roles("OPERATORE_BANCO")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("/rectify"))));

        // Un POST diretto di rettifica dopo l'anonimizzazione deve fallire senza ripristinare i dati.
        mvc.perform(post("/banco/reporting/sheets/" + submittedSheet.getId() + "/rectify")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("firstName", "Marco")
                        .param("lastName", "Neri")
                        .param("taxCode", "NREMRC82C15F839A")
                        .with(user(bancoUsername).roles("OPERATORE_BANCO")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/banco/reporting/sheets/" + submittedSheet.getId()))
                .andExpect(flash().attributeExists("rectifyError"));

        OperatorQuarterlySheet stillAnonymized = sheets.findById(submittedSheet.getId()).orElseThrow();
        assertThat(stillAnonymized.isAnonymized()).isTrue();
        assertThat(stillAnonymized.getFirstName()).isNull();
        assertThat(stillAnonymized.getLastName()).isNull();
        assertThat(stillAnonymized.getTaxCode()).isNull();
        assertThat(stillAnonymized.getHoursWorked()).isEqualByComparingTo("40.00");
        assertThat(stillAnonymized.getTotalBeneficiariesCount()).isEqualTo(12);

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
    void exportIncludesOptReadEvidenceOnlyForTheActingOperatorAccount() throws Exception {
        String adminUsername = ensureAdminUsername();
        UUID optOrgId = UUID.randomUUID();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        UserAccount firstOptUser = userAccounts.save(new UserAccount(
                "opt-op1-" + suffix,
                "opt-op1-" + suffix + "@example.org",
                "{noop}test",
                Role.OPERATORE_OPT,
                optOrgId,
                false));
        UserAccount secondOptUser = userAccounts.save(new UserAccount(
                "opt-op2-" + suffix,
                "opt-op2-" + suffix + "@example.org",
                "{noop}test",
                Role.OPERATORE_OPT,
                optOrgId,
                false));

        UUID commId = UUID.randomUUID();
        CommunicationRecipient optReceipt = new CommunicationRecipient(
                commId, RecipientKind.OPT, optOrgId, "OPT Territoriale");
        communicationRecipients.save(optReceipt);
        Instant openedAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        tx.executeWithoutResult(status ->
                communicationRecipients.markOpened(optReceipt.getId(), openedAt, firstOptUser.getId()));

        // Il primo operatore OPT vede la propria evidenza di apertura in JSON e CSV.
        String firstJson = mvc.perform(get("/admin/accounts/" + firstOptUser.getId() + "/export")
                        .param("format", "json")
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        assertThat(firstJson)
                .contains(commId.toString())
                .contains("\"recipientKind\": \"OPT\"")
                .contains("\"organizationId\": \"" + optOrgId + "\"")
                .contains(openedAt.toString());

        String firstCsv = mvc.perform(get("/admin/accounts/" + firstOptUser.getId() + "/export")
                        .param("format", "csv")
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        assertThat(firstCsv)
                .contains("communications_receipts,1,communicationId," + commId)
                .contains("communications_receipts,1,recipientKind,OPT")
                .contains("communications_receipts,1,openedAt," + openedAt);

        // Il secondo operatore della stessa OPT non eredita l'evidenza di lettura del collega.
        String secondJson = mvc.perform(get("/admin/accounts/" + secondOptUser.getId() + "/export")
                        .param("format", "json")
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        assertThat(secondJson).doesNotContain(commId.toString());

        String secondCsv = mvc.perform(get("/admin/accounts/" + secondOptUser.getId() + "/export")
                        .param("format", "csv")
                        .with(user(adminUsername).roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        assertThat(secondCsv).doesNotContain(commId.toString());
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
                sampleSheetContent("Elena", "Gialli", "GLLLNE90A41F839J"),
                accountId,
                Instant.now(),
                LocalDate.now());
        sheet.submit(
                sampleSheetContent("Elena", "Gialli", "GLLLNE90A41F839J"),
                accountId,
                Instant.now(),
                LocalDate.now());
        // Scheda inviata prima della #174, quando l'invio non controllava il carattere di controllo (quello giusto è J).
        ReflectionTestUtils.setField(sheet, "taxCode", "GLLLNE90A41F839K");
        sheets.save(sheet);

        // #174: da un codice con il carattere di controllo sbagliato non si ricavano luogo e data; la pagina chiede
        // di verificarlo o rettificarlo.
        String legacyPage = mvc.perform(get("/banco/reporting/sheets/" + sheet.getId())
                        .with(user(bancoUsername).roles("OPERATORE_BANCO")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(legacyPage).contains("id=\"codice-fiscale-da-verificare\"").doesNotContain("Napoli (NA)");

        // Codice fiscale non valido -> rifiutato con rectifyError senza alterare la scheda.
        mvc.perform(post("/banco/reporting/sheets/" + sheet.getId() + "/rectify")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("firstName", "Elena Maria")
                        .param("lastName", "Gialli")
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
                        .param("taxCode", "GLLLMR90A41H703D")
                        .with(user(bancoUsername).roles("OPERATORE_BANCO")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/banco/reporting/sheets/" + sheet.getId()))
                .andExpect(flash().attribute("rectified", true));

        OperatorQuarterlySheet rectified = sheets.findById(sheet.getId()).orElseThrow();
        assertThat(rectified.getFirstName()).isEqualTo("Elena Maria");
        assertThat(rectified.getLastName()).isEqualTo("Gialli-Rossi");
        assertThat(rectified.getTaxCode()).isEqualTo("GLLLMR90A41H703D");
        assertThat(rectified.getHoursWorked()).isEqualByComparingTo("40.00");
        assertThat(rectified.getTotalBeneficiariesCount()).isEqualTo(12);

        // #174: luogo e data di nascita non si salvano, la pagina li ricava dal codice fiscale rettificato.
        String detailPage = mvc.perform(get("/banco/reporting/sheets/" + sheet.getId())
                        .with(user(bancoUsername).roles("OPERATORE_BANCO")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(detailPage).contains("Salerno (SA)", "01/01/1990").doesNotContain("codice-fiscale-da-verificare");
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
        return new OperatorSheetContent(
                firstName,
                lastName,
                taxCode,
                OperatorEmploymentType.INTERNO,
                OperatorContractType.FULL_TIME_INDETERMINATO,
                OperatorContractLevel.D1,
                new BigDecimal("22.50"),
                new BigDecimal("40.00"),
                5,
                12,
                2,
                defaultCategoryCounts(),
                Set.of(),
                "Raccordo con servizi sociali territoriali",
                true,
                firstName + " " + lastName);
    }

    private static Map<RecipientCategory, Integer> defaultCategoryCounts() {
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
        return counts;
    }
}