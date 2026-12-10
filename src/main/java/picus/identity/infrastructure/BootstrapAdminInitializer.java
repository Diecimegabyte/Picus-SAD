package picus.identity.infrastructure;

import java.time.Instant;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.domain.PasswordPolicy;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/**
 * Crea il primo {@link Role#AMMINISTRATORE_ACCOUNT} su un database nuovo tramite variabili d'ambiente,
 * consentendo il primo accesso quando il profilo {@code demo} non è attivo (#158).
 *
 * <p>Se le proprietà {@code picus.security.bootstrap-admin.*} non sono valorizzate, non fa nulla.
 * Se nel database esiste già un Amministratore Account, l'inizializzatore è idempotente e ignora
 * eventuali variabili residue. Non scrive username, email o password nei log (QS-03, QS-04).
 */
@Slf4j
@Component
@Order(2)
class BootstrapAdminInitializer implements ApplicationRunner {

    private final UserAccountRepository userAccounts;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String email;
    private final String password;

    BootstrapAdminInitializer(
            UserAccountRepository userAccounts,
            PasswordEncoder passwordEncoder,
            @Value("${picus.security.bootstrap-admin.username:}") String username,
            @Value("${picus.security.bootstrap-admin.email:}") String email,
            @Value("${picus.security.bootstrap-admin.password:}") String password) {
        this.userAccounts = userAccounts;
        this.passwordEncoder = passwordEncoder;
        this.username = username == null ? "" : username.trim();
        this.email = email == null ? "" : email.trim();
        this.password = password == null ? "" : password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean hasUsername = !username.isBlank();
        boolean hasEmail = !email.isBlank();
        boolean hasPassword = !password.isBlank();

        if (!hasUsername && !hasEmail && !hasPassword) {
            return;
        }
        if (!userAccounts.findByRoleInOrderByUsernameAsc(List.of(Role.AMMINISTRATORE_ACCOUNT)).isEmpty()) {
            return;
        }
        if (!hasUsername || !hasEmail || !hasPassword) {
            throw new IllegalStateException(
                    "Configurazione incompleta per il primo Amministratore Account: "
                            + "impostare PICUS_SECURITY_BOOTSTRAP_ADMIN_USERNAME, "
                            + "PICUS_SECURITY_BOOTSTRAP_ADMIN_EMAIL e PICUS_SECURITY_BOOTSTRAP_ADMIN_PASSWORD.");
        }
        PasswordPolicy.checkLength(password);

        UserAccount admin = new UserAccount(
                username,
                email,
                passwordEncoder.encode(password),
                Role.AMMINISTRATORE_ACCOUNT,
                null,
                true);
        admin.recordCreation("system", Instant.now());
        UserAccount saved = userAccounts.save(admin);
        log.info("Creato primo Amministratore Account di bootstrap (id={})", saved.getId());
    }
}