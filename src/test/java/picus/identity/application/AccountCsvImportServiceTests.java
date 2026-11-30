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
import picus.identity.domain.Role;
import picus.identity.domain.UserAccountRepository;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account-csv-import")
@Transactional
@WithMockUser(username = "amministratore-account", roles = "AMMINISTRATORE_ACCOUNT")
class AccountCsvImportServiceTests {

    private static final String HEADER =
        "tipo;username;email;password;ragione_sociale;codice_comune;indirizzo;codice_fiscale;referente;"
            + "stato_opt;tipologia_operatore;nome_completo;telefono";

    @Autowired AccountCsvImportService importer;
    @Autowired UserAccountRepository userAccounts;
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
}
