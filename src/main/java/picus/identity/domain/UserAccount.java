package picus.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Account con cui una persona accede a PICUS (US-02).
 *
 * <p>Si accede con lo username o con l'email. La password è salvata solo come hash (ADR-005). Gli
 * Operatori OPT hanno sempre un'organizzazione; gli utenti del Banco non ne hanno, come dice
 * {@code CurrentUser} in {@code identity.api}. Non contiene dati anagrafici. Username ed email sono
 * salvati in minuscolo, così l'unicità nel database vale anche ignorando maiuscole e minuscole.
 */
@Entity
@Table(name = "user_accounts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAccount {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Role role;

    private UUID organizationId;

    @Column(nullable = false)
    private boolean passwordChangeRequired;

    @Column(nullable = false)
    private boolean active = true;
    /**
     * Crea un account.
     *
     * @param username nome di accesso, senza {@code @} per non confondersi con un'email
     * @param email email di accesso
     * @param passwordHash hash della password, mai la password in chiaro
     * @param role ruolo dell'account
     * @param organizationId organizzazione, obbligatoria per gli Operatori OPT e assente per gli altri ruoli
     * @param passwordChangeRequired {@code true} se al primo accesso l'utente deve cambiare la password
     */
    public UserAccount(String username, String email, String passwordHash, Role role, UUID organizationId,
            boolean passwordChangeRequired) {
        if (username == null || username.isBlank() || username.contains("@")) {
            throw new IllegalArgumentException("Lo username è obbligatorio e non può contenere '@'");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("L'email non è valida");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("L'hash della password è obbligatorio");
        }
        if (role == null) {
            throw new IllegalArgumentException("Il ruolo è obbligatorio");
        }
        if ((role == Role.OPERATORE_OPT) != (organizationId != null)) {
            throw new IllegalArgumentException("Solo gli Operatori OPT hanno un'organizzazione, ed è obbligatoria");
        }
        this.username = username.toLowerCase(Locale.ROOT);
        this.email = email.toLowerCase(Locale.ROOT);
        this.passwordHash = passwordHash;
        this.role = role;
        this.organizationId = organizationId;
        this.passwordChangeRequired = passwordChangeRequired;
    }

    /**
     * Sostituisce l'hash della password e toglie l'obbligo di cambiarla.
     *
     * @param newPasswordHash hash della nuova password, mai la password in chiaro
     */
    public void changePassword(String newPasswordHash) {
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new IllegalArgumentException("L'hash della nuova password è obbligatorio");
        }
        this.passwordHash = newPasswordHash;
        this.passwordChangeRequired = false;
    }

    /**
 * Disattiva l'account senza eliminare i dati associati.
 */
    public void deactivate() {
    this.active = false;
    }

}
