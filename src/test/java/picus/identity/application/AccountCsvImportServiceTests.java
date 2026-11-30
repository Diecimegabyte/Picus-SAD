package picus.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.domain.OperatorType;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccountRepository;
import picus.organizations.api.OrganizationQueryService;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account-csv-import")
@Transactional
@WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
class AccountCsvImportServiceTests {

    private static final String HEADER =
        "tipo;username;email;password;ragione_sociale;codice_comune;indirizzo;codice_fiscale;referente;"
            + "stato_opt;tipologia_operatore;nome_completo;telefono";

    @Autowired AccountCsvImportService importer;
    @Autowired UserAccountRepository userAccounts;
    @Autowired OrganizationQueryService organizations;
    @Autowired AccountAdministrationService accounts;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void importsActiveOptsAndOperatorsAndReportsInvalidAndDuplicateRows() {
        String csv = HEADER + "\n"
            + "OPT;opt-attiva;opt@example.org;password-lungo-123;\"Coop; Alpha\";063049;Via Roma;CF001;Mario;"
            + "ATTIVA;;;\n"
            + "OPT;opt-cessata;cessata@example.org;password-lungo-123;Coop Cessata;063049;Via Roma;CF002;Luigi;"
            + "CESSATA;;;\n"
            + "OPERATORE;operatore;operatore@example.org;\" password-lungo-123 \";;;;;;;ESTERNO;Anna Bianchi;081000\n"
            + "OPERATORE;opt-attiva;duplicato@example.org;password-lungo-123;;;;;;;INTERNO;Nome Duplicato;081001\n"
            + "OPERATORE;senza-email;;password-lungo-123;;;;;;;INTERNO;Nome Invalido;081002\n";

        AccountCsvImportResult result = importer.importCsv(csv.getBytes(StandardCharsets.UTF_8));

        assertThat(result.importedRows()).isEqualTo(2);
        assertThat(result.discardedCount()).isEqualTo(3);
        assertThat(result.discardedRows()).extracting(DiscardedAccountCsvRow::reason)
            .contains("OPT cessata", "Username o email duplicati nel file", "Email obbligatorio");
        var opt = userAccounts.findByUsernameOrEmail("opt-attiva").orElseThrow();
        var operator = userAccounts.findByUsernameOrEmail("operatore").orElseThrow();
        assertThat(opt.getRole()).isEqualTo(Role.OPERATORE_OPT);
        assertThat(opt.isActive()).isTrue();
        assertThat(opt.isPasswordChangeRequired()).isTrue();
        assertThat(operator.getRole()).isEqualTo(Role.OPERATORE_PAGATO_DAL_BANCO);
        assertThat(operator.isActive()).isTrue();
        assertThat(operator.isPasswordChangeRequired()).isTrue();
        assertThat(passwordEncoder.matches(" password-lungo-123 ", operator.getPasswordHash())).isTrue();
        assertThat(userAccounts.findByUsernameOrEmail("opt-cessata")).isEmpty();
    }

    @Test
    void rejectsInvalidStructureBeforeImportingAnyRows() {
        String csv = "tipo;username;email\nOPT;opt-test;test@example.org";

        assertThatThrownBy(() -> importer.importCsv(csv.getBytes(StandardCharsets.UTF_8)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Intestazione CSV non valida");
        assertThat(userAccounts.existsByUsername("opt-test")).isFalse();
    }

    @Test
    void rejectsMalformedQuotedCsvBeforeImportingAnyRows() {
        String csv = HEADER + "\nOPT;opt-test;test@example.org;password-lungo-123;\"Coop non chiusa";

        assertThatThrownBy(() -> importer.importCsv(csv.getBytes(StandardCharsets.UTF_8)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("campo tra virgolette non chiuso");
        assertThat(userAccounts.existsByUsername("opt-test")).isFalse();
    }

    @Test
    void acceptsUtf8BomBeforeTheHeader() {
        String csv = "\uFEFF" + HEADER + "\n"
            + "OPERATORE;bom-operatore;bom@example.org;password-lungo-123;;;;;;;INTERNO;Mario Rossi;081000\n";

        AccountCsvImportResult result = importer.importCsv(csv.getBytes(StandardCharsets.UTF_8));

        assertThat(result.importedRows()).isEqualTo(1);
        assertThat(userAccounts.existsByUsername("bom-operatore")).isTrue();
    }

    @Test
    void discardsRowsWithUsernameOrEmailAlreadyInDatabase() {
        accounts.createOperatorAccount(new NewOperatorAccount("existing-user", "existing@example.org",
            "password-lungo-123", OperatorType.INTERNO, "Utente Esistente", "081000"));
        String csv = HEADER + "\n"
            + "OPERATORE;existing-user;other@example.org;password-lungo-123;;;;;;;INTERNO;Nome;081001\n"
            + "OPERATORE;other-user;existing@example.org;password-lungo-123;;;;;;;INTERNO;Nome;081002\n";

        AccountCsvImportResult result = importer.importCsv(csv.getBytes(StandardCharsets.UTF_8));

        assertThat(result.importedRows()).isZero();
        assertThat(result.discardedRows()).extracting(DiscardedAccountCsvRow::reason)
            .containsExactly("Lo username è già in uso", "L'email è già in uso");
        assertThat(userAccounts.existsByUsername("other-user")).isFalse();
    }

    @Test
    void rejectsWrongColumnCountBeforeImportingAnyRows() {
        String csv = HEADER + "\n"
            + "OPERATORE;valid-operatore;valid@example.org;password-lungo-123;;;;;;;INTERNO;Mario Rossi;081000\n"
            + "OPERATORE;wrong-columns;wrong@example.org;password-lungo-123;;;;;;;INTERNO;Nome\n";

        assertThatThrownBy(() -> importer.importCsv(csv.getBytes(StandardCharsets.UTF_8)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("CSV non valido alla riga 3")
            .hasMessageContaining("numero di colonne diverso dall'intestazione");

        assertThat(userAccounts.existsByUsername("valid-operatore")).isFalse();
        assertThat(userAccounts.existsByUsername("wrong-columns")).isFalse();
    }

    @Test
    void discardsOptWhenTaxCodeAlreadyExistsInArchive() {
        accounts.createOptAccount(new NewOptAccount("existing-opt", "existing-opt@example.org",
            "password-lungo-123", "OPT Esistente", "063049", "Via Roma", "CF-ARCHIVIATO", "Mario Rossi"));
        String csv = HEADER + "\n"
            + "OPT;duplicate-opt;duplicate-opt@example.org;password-lungo-123;Nuova OPT;063049;Via Napoli;"
            + "cf-archiviato;Luigi Bianchi;ATTIVA;;;\n";

        AccountCsvImportResult result = importer.importCsv(csv.getBytes(StandardCharsets.UTF_8));

        assertThat(organizations.existsOptByTaxCode("CF-ARCHIVIATO")).isTrue();
        assertThat(result.importedRows()).isZero();
        assertThat(result.discardedRows()).singleElement()
            .extracting(DiscardedAccountCsvRow::reason)
            .isEqualTo("Codice fiscale OPT già presente in archivio");
        assertThat(userAccounts.existsByUsername("duplicate-opt")).isFalse();
    }
}
