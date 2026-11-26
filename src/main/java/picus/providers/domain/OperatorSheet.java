package picus.providers.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Scheda di un operatore proposto dal sistema (US-06): qualifica, modalità di lavoro e contatto dell'erogatore.
 *
 * <p>Il Banco vede tutte le schede. Per gli operatori del Banco i contatti non sono salvati qui: si leggono
 * dall'account. Gli operatori delle OPT lavorano solo in presenza.
 */
@Entity
@Table(name = "operator_sheets",
    uniqueConstraints = @UniqueConstraint(name = "uk_operator_sheet_account", columnNames = "account_user_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OperatorSheet {

    private static final int MAX_QUALIFICATION = 120;
    /** Lunghezze massime dei contatti, uguali a quelle del form. */
    public static final int MAX_NAME = 150;
    public static final int MAX_PHONE = 40;
    public static final int MAX_EMAIL = 150;

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID providerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private OperatorSheetCategory category;

    private UUID accountUserId;

    @Column(nullable = false, length = MAX_QUALIFICATION)
    private String qualification;

    private boolean inPerson;

    private boolean remote;

    @Column(length = MAX_NAME)
    private String fullName;

    @Column(length = MAX_PHONE)
    private String phone;

    @Column(length = MAX_EMAIL)
    private String email;

    private OperatorSheet(UUID id, UUID providerId, OperatorSheetCategory category, UUID accountUserId,
                          String qualification, boolean inPerson, boolean remote,
                          String fullName, String phone, String email) {
        this.id = Objects.requireNonNull(id, "Identificativo obbligatorio");
        if (providerId == null) {
            throw new IllegalArgumentException("L'erogatore è obbligatorio.");
        }
        if (category == null) {
            throw new IllegalArgumentException("La categoria è obbligatoria.");
        }
        if (category == OperatorSheetCategory.OPERATORE_DEL_BANCO && accountUserId == null) {
            throw new IllegalArgumentException("Un operatore del Banco richiede il suo account.");
        }
        if (category != OperatorSheetCategory.OPERATORE_DEL_BANCO && accountUserId != null) {
            throw new IllegalArgumentException("Solo un operatore del Banco ha un account.");
        }
        checkModes(category, inPerson, remote);
        this.providerId = providerId;
        this.category = category;
        this.accountUserId = accountUserId;
        this.qualification = checkedQualification(qualification);
        this.inPerson = inPerson;
        this.remote = remote;
        if (accountUserId == null) {
            checkContacts(fullName, phone, email);
            this.fullName = fullName.trim();
            this.phone = phone.trim();
            this.email = email.trim();
        }
    }

    /**
     * Scheda di un Operatore pagato dal Banco; nome, telefono ed email restano nell'account.
     *
     * @param providerId erogatore che risponde (il candidato dell'operatore)
     * @param accountUserId account dell'operatore
     * @param qualification qualifica professionale
     * @param inPerson lavora in presenza
     * @param remote lavora a distanza
     * @return la scheda
     */
    public static OperatorSheet forBancoOperator(UUID providerId, UUID accountUserId, String qualification,
                                                 boolean inPerson, boolean remote) {
        return new OperatorSheet(UUID.randomUUID(), providerId, OperatorSheetCategory.OPERATORE_DEL_BANCO,
            accountUserId, qualification, inPerson, remote, null, null, null);
    }

    /**
     * Scheda di un operatore di tipo 3 messo a disposizione da un'OPT: sempre in presenza.
     *
     * @param providerId candidato dell'operatore, che risponde per l'OPT
     * @param fullName nome e cognome
     * @param phone telefono
     * @param email email di contatto
     * @param qualification qualifica professionale
     * @return la scheda
     */
    public static OperatorSheet forOptOperator(UUID providerId, String fullName, String phone, String email,
                                               String qualification) {
        return new OperatorSheet(UUID.randomUUID(), providerId, OperatorSheetCategory.OPERATORE_OPT, null,
            qualification, true, false, fullName, phone, email);
    }

    /**
     * Scheda di un psicologo interno del Centro PICUS.
     *
     * @param providerId candidato del Centro PICUS, che risponde per il Banco
     * @param fullName nome e cognome
     * @param phone telefono
     * @param email email di contatto
     * @param qualification qualifica professionale
     * @param inPerson lavora in presenza
     * @param remote lavora a distanza
     * @return la scheda
     */
    public static OperatorSheet forCentroStaff(UUID providerId, String fullName, String phone, String email,
                                               String qualification, boolean inPerson, boolean remote) {
        return forCentroStaff(UUID.randomUUID(), providerId, fullName, phone, email, qualification, inPerson, remote);
    }

    /**
     * Come {@link #forCentroStaff(UUID, String, String, String, String, boolean, boolean)}, ma con identificativo
     * scelto: serve ai dati demo, che devono restare idempotenti.
     *
     * @param id identificativo della scheda
     * @param providerId candidato del Centro PICUS
     * @param fullName nome e cognome
     * @param phone telefono
     * @param email email di contatto
     * @param qualification qualifica professionale
     * @param inPerson lavora in presenza
     * @param remote lavora a distanza
     * @return la scheda
     */
    public static OperatorSheet forCentroStaff(UUID id, UUID providerId, String fullName, String phone, String email,
                                               String qualification, boolean inPerson, boolean remote) {
        return new OperatorSheet(id, providerId, OperatorSheetCategory.CENTRO_PICUS, null,
            qualification, inPerson, remote, fullName, phone, email);
    }

    /**
     * Aggiorna qualifica e modalità di lavoro. Gli operatori delle OPT restano solo in presenza.
     *
     * @param qualification nuova qualifica
     * @param inPerson lavora in presenza
     * @param remote lavora a distanza
     */
    public void updateDetails(String qualification, boolean inPerson, boolean remote) {
        checkModes(category, inPerson, remote);
        this.qualification = checkedQualification(qualification);
        this.inPerson = inPerson;
        this.remote = remote;
    }

    /**
     * Aggiorna i contatti. Non è possibile per gli operatori del Banco: i loro contatti stanno nell'account.
     *
     * @param fullName nome e cognome
     * @param phone telefono
     * @param email email di contatto
     */
    public void updateContacts(String fullName, String phone, String email) {
        if (hasAccount()) {
            throw new IllegalStateException("I contatti degli operatori del Banco si modificano dall'account.");
        }
        checkContacts(fullName, phone, email);
        this.fullName = fullName.trim();
        this.phone = phone.trim();
        this.email = email.trim();
    }

    /**
     * Dice se la scheda è collegata a un account (solo operatori del Banco).
     *
     * @return {@code true} se c'è un account
     */
    public boolean hasAccount() {
        return accountUserId != null;
    }

    private static void checkModes(OperatorSheetCategory category, boolean inPerson, boolean remote) {
        if (category == OperatorSheetCategory.OPERATORE_OPT && (!inPerson || remote)) {
            throw new IllegalArgumentException("Gli operatori delle OPT lavorano solo in presenza.");
        }
        if (!inPerson && !remote) {
            throw new IllegalArgumentException("Indica almeno una modalità: in presenza o a distanza.");
        }
    }

    private static String checkedQualification(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("La qualifica è obbligatoria.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_QUALIFICATION) {
            throw new IllegalArgumentException("La qualifica non può superare " + MAX_QUALIFICATION + " caratteri.");
        }
        return trimmed;
    }

    private static void checkContacts(String fullName, String phone, String email) {
        if (fullName == null || fullName.isBlank() || phone == null || phone.isBlank()
                || email == null || email.isBlank()) {
            throw new IllegalArgumentException("Nome, telefono ed email sono obbligatori per questo operatore.");
        }
        if (fullName.trim().length() > MAX_NAME || phone.trim().length() > MAX_PHONE
                || email.trim().length() > MAX_EMAIL) {
            throw new IllegalArgumentException("Nome ed email non possono superare " + MAX_NAME
                + " caratteri, il telefono " + MAX_PHONE + ".");
        }
        if (!email.trim().contains("@")) {
            throw new IllegalArgumentException("L'email non è valida.");
        }
    }
}
