package picus.identity.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.domain.UserAccountRepository;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account-csv-import-flow")
@AutoConfigureMockMvc
@Transactional
class AccountCsvImportFlowTests {

    private static final String HEADER =
        "tipo;username;email;password;ragione_sociale;codice_comune;indirizzo;codice_fiscale;referente;"
            + "stato_opt;tipologia_operatore;nome_completo;telefono";

    @Autowired MockMvc mvc;
    @Autowired UserAccountRepository userAccounts;

    @Test
    void administratorCanUploadCsvAndSeeImportSummary() throws Exception {
        String csv = HEADER + "\n"
            + "OPERATORE;csv-operatore;csv@example.org;password-lungo-123;;;;;;;INTERNO;Mario Rossi;081000\n";
        MockMultipartFile file = new MockMultipartFile(
            "file", "accounts.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        var upload = mvc.perform(multipart("/admin/accounts/import").file(file).with(csrf())
                .with(user("amministratore-account").roles("AMMINISTRATORE_ACCOUNT")))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/accounts/import"))
            .andExpect(flash().attributeExists("importResult"))
            .andReturn();

        mvc.perform(get("/admin/accounts/import")
                .flashAttrs(upload.getFlashMap())
                .with(user("amministratore-account").roles("AMMINISTRATORE_ACCOUNT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Righe importate:")))
            .andExpect(content().string(not(containsString("password-lungo-123"))));
        assertThat(userAccounts.findByUsernameOrEmail("csv-operatore")).isPresent();
    }

    @Test
    void nonAdministratorCannotUploadCsv() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "accounts.csv", "text/csv", HEADER.getBytes(StandardCharsets.UTF_8));

        mvc.perform(multipart("/admin/accounts/import").file(file).with(csrf())
                .with(user("operatore").roles("OPERATORE_BANCO")))
            .andExpect(status().isForbidden());
    }

    @Test
    void nonAdministratorCannotOpenImportPage() throws Exception {
        mvc.perform(get("/admin/accounts/import")
                .with(user("operatore").roles("OPERATORE_BANCO")))
            .andExpect(status().isForbidden());
    }

    @Test
    void emptyUploadShowsExplicitErrorWithoutCreatingAccounts() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "accounts.csv", "text/csv", new byte[0]);

        var result = mvc.perform(multipart("/admin/accounts/import").file(file).with(csrf())
                .with(user("amministratore-account").roles("AMMINISTRATORE_ACCOUNT")))
            .andExpect(status().is3xxRedirection())
            .andExpect(flash().attributeExists("error"))
            .andReturn();

        assertThat(result.getFlashMap().get("error")).isEqualTo("Seleziona un file CSV non vuoto.");
        assertThat(result.getFlashMap().get("importResult")).isNull();
    }
}
