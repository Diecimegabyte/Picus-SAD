package picus.identity.infrastructure;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/**
 * Crea gli account demo all'avvio, se non esistono già.
 *
 * <p>Account demo solo per la demo locale (ADR-005). Il secondo Operatore OPT esiste perché si possa
 * provare l'isolamento tra organizzazioni (QS-01, AB-01): due OPT con dati separati.
 * {@code @Order(1)}: deve precedere il seed delle richieste demo, che impersona questi account.
 */
@Component
@Order(1)
class DemoUsersInitializer implements ApplicationRunner {

    static final UUID OPT_ALPHA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OPT_BETA_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final UserAccountRepository userAccounts;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;
    private final String demoOptEmail;
    private final String adminEmail;

    DemoUsersInitializer(
            UserAccountRepository userAccounts,
            PasswordEncoder passwordEncoder,
            @Value("${picus.security.demo-password}") String demoPassword,
            @Value("${picus.demo.opt-email:}") String demoOptEmail,
            @Value("${picus.demo.admin-email}") String adminEmail) {
        this.userAccounts = userAccounts;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
        this.demoOptEmail = demoOptEmail.trim();
        this.adminEmail = adminEmail.trim();
    }

    /**
     * Crea gli account demo che mancano. Un account già presente non viene toccato.
     *
     * @param args argomenti dell'applicazione, non usati
     */
    @Override
    public void run(ApplicationArguments args) {
        createIfMissing("operatore-banco", Role.OPERATORE_BANCO, null);
        createIfMissing("operatore-opt", Role.OPERATORE_OPT, OPT_ALPHA_ID);
        createIfMissing("operatore-opt-2", Role.OPERATORE_OPT, OPT_BETA_ID);
        createIfMissing("operatore-pagato-dal-banco", Role.OPERATORE_PAGATO_DAL_BANCO, null);
        createIfMissing("amministratore-account", Role.AMMINISTRATORE_ACCOUNT, null, adminEmail);
    }

    /**
     * Gli account demo partono senza obbligo di cambio password: il database in memoria si ricrea a ogni avvio.
     */
    private void createIfMissing(String username, Role role, UUID organizationId) {
        String email = username.equals("operatore-opt") && !demoOptEmail.isBlank()
                ? demoOptEmail : username + "@picus.example";
        createIfMissing(username, role, organizationId, email);
    }

    private void createIfMissing(String username, Role role, UUID organizationId, String email) {
        if (userAccounts.existsByUsername(username)) {
            return;
        }
        userAccounts.save(new UserAccount(
            username,
            email,
            passwordEncoder.encode(demoPassword),
            role,
            organizationId,
            false));
    }
}
