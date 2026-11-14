package picus.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class PasswordServiceTests {

    private static final String CURRENT = "password-attuale";

    @Mock
    UserAccountRepository userAccounts;

    private final PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

    private PasswordService service;
    private UserAccount account;

    @BeforeEach
    void setUp() {
        service = new PasswordService(userAccounts, encoder);
        account = new UserAccount("operatore-banco", "banco@example.org", encoder.encode(CURRENT),
            Role.OPERATORE_BANCO, null, true);
        when(userAccounts.findByUsernameOrEmail("operatore-banco")).thenReturn(Optional.of(account));
    }

    @Test
    void wrongCurrentPasswordIsRejected() {
        assertThatThrownBy(() -> service.changePassword("operatore-banco", "sbagliata", "nuova-password-lunga"))
            .isInstanceOf(IllegalArgumentException.class);
        verify(userAccounts, never()).save(any());
    }

    @Test
    void elevenCharactersAreRejected() {
        assertThatThrownBy(() -> service.changePassword("operatore-banco", CURRENT, "a".repeat(11)))
            .isInstanceOf(IllegalArgumentException.class);
        verify(userAccounts, never()).save(any());
    }

    @Test
    void twelveCharactersAreAccepted() {
        service.changePassword("operatore-banco", CURRENT, "a".repeat(12));

        assertThat(encoder.matches("a".repeat(12), account.getPasswordHash())).isTrue();
        assertThat(account.isPasswordChangeRequired()).isFalse();
        verify(userAccounts).save(account);
    }

    @Test
    void sixtyFiveCharactersAreRejected() {
        assertThatThrownBy(() -> service.changePassword("operatore-banco", CURRENT, "a".repeat(65)))
            .isInstanceOf(IllegalArgumentException.class);
        verify(userAccounts, never()).save(any());
    }

    @Test
    void moreThan72BytesAreRejectedEvenWithFewerCharacters() {
        // 40 caratteri, 80 byte in UTF-8
        assertThatThrownBy(() -> service.changePassword("operatore-banco", CURRENT, "è".repeat(40)))
            .isInstanceOf(IllegalArgumentException.class);
        verify(userAccounts, never()).save(any());
    }

    @Test
    void samePasswordAsCurrentIsRejected() {
        assertThatThrownBy(() -> service.changePassword("operatore-banco", CURRENT, CURRENT))
            .isInstanceOf(IllegalArgumentException.class);
        verify(userAccounts, never()).save(any());
    }
}
