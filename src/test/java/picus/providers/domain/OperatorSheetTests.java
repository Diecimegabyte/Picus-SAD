package picus.providers.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class OperatorSheetTests {

    private static final UUID PROVIDER = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final UUID ACCOUNT = UUID.fromString("77777777-7777-7777-7777-777777777777");

    @Test
    void bancoOperatorSheetIsLinkedToAccountWithoutContacts() {
        OperatorSheet sheet = OperatorSheet.forBancoOperator(PROVIDER, ACCOUNT, "Assistente sociale", true, false);

        assertThat(sheet.getCategory()).isEqualTo(OperatorSheetCategory.OPERATORE_DEL_BANCO);
        assertThat(sheet.getAccountUserId()).isEqualTo(ACCOUNT);
        assertThat(sheet.hasAccount()).isTrue();
        assertThat(sheet.isInPerson()).isTrue();
        assertThat(sheet.isRemote()).isFalse();
        assertThat(sheet.getFullName()).isNull();
        assertThat(sheet.getEmail()).isNull();
        assertThat(sheet.getPhone()).isNull();
    }

    @Test
    void bancoOperatorNeedsAnAccount() {
        assertThatThrownBy(() -> OperatorSheet.forBancoOperator(PROVIDER, null, "Psicologo", true, false))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void optOperatorIsAlwaysInPersonAndHasContacts() {
        OperatorSheet sheet = OperatorSheet.forOptOperator(PROVIDER, "Anna Verdi", "081 000 0003",
            "anna@picus.example", "Educatore");

        assertThat(sheet.getCategory()).isEqualTo(OperatorSheetCategory.OPERATORE_OPT);
        assertThat(sheet.isInPerson()).isTrue();
        assertThat(sheet.isRemote()).isFalse();
        assertThat(sheet.hasAccount()).isFalse();
        assertThat(sheet.getEmail()).isEqualTo("anna@picus.example");
    }

    @Test
    void optOperatorCannotBeRemoteNorOutOfPerson() {
        OperatorSheet sheet = OperatorSheet.forOptOperator(PROVIDER, "Anna Verdi", "081 000 0003",
            "anna@picus.example", "Educatore");

        assertThatThrownBy(() -> sheet.updateDetails("Educatore", true, true))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Gli operatori delle OPT lavorano solo in presenza.");
        assertThatThrownBy(() -> sheet.updateDetails("Educatore", false, true))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void centroStaffSheetKeepsItsModes() {
        OperatorSheet sheet = OperatorSheet.forCentroStaff(PROVIDER, "Lucia Bianchi", "081 000 0001",
            "lucia@picus.example", "Psicologo", false, true);

        assertThat(sheet.getCategory()).isEqualTo(OperatorSheetCategory.CENTRO_PICUS);
        assertThat(sheet.isInPerson()).isFalse();
        assertThat(sheet.isRemote()).isTrue();
        assertThat(sheet.hasAccount()).isFalse();
    }

    @Test
    void atLeastOneModeIsRequired() {
        assertThatThrownBy(() -> OperatorSheet.forCentroStaff(PROVIDER, "Lucia Bianchi", "081 000 0001",
            "lucia@picus.example", "Psicologo", false, false))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void contactsAreRequiredWithoutAccount() {
        assertThatThrownBy(() -> OperatorSheet.forCentroStaff(PROVIDER, "Lucia Bianchi", " ",
            "lucia@picus.example", "Psicologo", true, false))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> OperatorSheet.forCentroStaff(PROVIDER, "Lucia Bianchi", "081 000 0001",
            "senza-chiocciola", "Psicologo", true, false))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("L'email non è valida.");
    }

    @Test
    void updateContactsIsRejectedForBancoOperator() {
        OperatorSheet sheet = OperatorSheet.forBancoOperator(PROVIDER, ACCOUNT, "Assistente sociale", true, false);

        assertThatThrownBy(() -> sheet.updateContacts("Mario Rossi", "081 000 0004", "mario@picus.example"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("I contatti degli operatori del Banco si modificano dall'account.");
    }

    @Test
    void updateContactsChangesSheetWithoutAccount() {
        OperatorSheet sheet = OperatorSheet.forCentroStaff(PROVIDER, "Lucia Bianchi", "081 000 0001",
            "lucia@picus.example", "Psicologo", false, true);

        sheet.updateContacts(" Lucia Neri ", "081 000 0005", " lucia.neri@picus.example ");

        assertThat(sheet.getFullName()).isEqualTo("Lucia Neri");
        assertThat(sheet.getPhone()).isEqualTo("081 000 0005");
        assertThat(sheet.getEmail()).isEqualTo("lucia.neri@picus.example");
    }

    @Test
    void blankQualificationIsRejected() {
        assertThatThrownBy(() -> OperatorSheet.forBancoOperator(PROVIDER, ACCOUNT, "   ", true, false))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> OperatorSheet.forBancoOperator(PROVIDER, ACCOUNT, "x".repeat(121), true, false))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void forCentroStaffAcceptsFixedId() {
        UUID id = UUID.fromString("99999999-9999-9999-9999-999999999991");

        OperatorSheet sheet = OperatorSheet.forCentroStaff(id, PROVIDER, "Lucia Bianchi", "081 000 0001",
            "lucia@picus.example", "Psicologo", false, true);

        assertThat(sheet.getId()).isEqualTo(id);
    }
}
