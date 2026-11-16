package picus.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import picus.identity.domain.PasswordResetToken;
import picus.identity.domain.PasswordResetTokenRepository;
import picus.identity.domain.ResetLinkSender;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTests {

    private static final String BASE_URL = "http://localhost:8080";
    private static final String LINK_PREFIX = BASE_URL + "/password-reset?token=";
    private static final String CURRENT = "password-attuale";
    private static final UUID ACCOUNT_ID = UUID.randomUUID();

    @Mock
    UserAccountRepository userAccounts;

    @Mock
    PasswordResetTokenRepository tokens;

    @Mock
    ResetLinkSender resetLinkSender;

    private final PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

    private PasswordResetService service;
    private UserAccount account;

    @BeforeEach
    void setUp() {
        PasswordService passwordService = new PasswordService(userAccounts, encoder);
        service = new PasswordResetService(userAccounts, tokens, resetLinkSender, passwordService, BASE_URL);
        account = new UserAccount("operatore-banco", "banco@example.org", encoder.encode(CURRENT),
            Role.OPERATORE_BANCO, null, true);
        ReflectionTestUtils.setField(account, "id", ACCOUNT_ID);
        lenient().when(tokens.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void unknownUserGetsNothing() {
        service.requestReset("nessuno");

        verify(tokens, never()).save(any());
        verifyNoInteractions(resetLinkSender);
    }

    @Test
    void knownUserGetsTokenAndLinkByEmail() {
        when(userAccounts.findByUsernameOrEmail("banco@example.org")).thenReturn(Optional.of(account));

        Instant before = Instant.now();
        service.requestReset("banco@example.org");

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokens).save(tokenCaptor.capture());
        PasswordResetToken token = tokenCaptor.getValue();

        ArgumentCaptor<String> linkCaptor = ArgumentCaptor.forClass(String.class);
        verify(resetLinkSender).send(eq("banco@example.org"), linkCaptor.capture());
        String link = linkCaptor.getValue();
        assertThat(link).startsWith(LINK_PREFIX);
        String rawToken = link.substring(LINK_PREFIX.length());

        assertThat(token.getTokenHash()).hasSize(64).isNotEqualTo(rawToken);
        assertThat(token.getUserAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(token.isUsed()).isFalse();
        Duration validity = Duration.between(before, token.getExpiresAt());
        assertThat(validity).isBetween(Duration.ofMinutes(29), Duration.ofMinutes(31));
    }

    @Test
    void validTokenChangesPasswordAndMarksTokenUsed() {
        PasswordResetToken token = requestAndCaptureToken();
        when(userAccounts.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        service.resetPassword(rawTokenFromLink(), "nuova-password-lunga");

        assertThat(encoder.matches("nuova-password-lunga", account.getPasswordHash())).isTrue();
        assertThat(account.isPasswordChangeRequired()).isFalse();
        assertThat(token.isUsed()).isTrue();
        verify(tokens, times(2)).save(token);
    }

    @Test
    void newResetLinkInvalidatesOlderUnusedLink() {
        PasswordResetToken older = new PasswordResetToken("hash-vecchio", ACCOUNT_ID, Instant.now().plusSeconds(600));
        when(userAccounts.findByUsernameOrEmail("banco@example.org")).thenReturn(Optional.of(account));
        when(tokens.findByUserAccountIdAndUsedFalse(ACCOUNT_ID)).thenReturn(List.of(older));

        service.requestReset("banco@example.org");

        assertThat(older.isUsableAt(Instant.now())).isFalse();
    }

    @Test
    void successfulResetInvalidatesOtherUnusedLinks() {
        PasswordResetToken current = requestAndCaptureToken();
        PasswordResetToken other = new PasswordResetToken("hash-altro", ACCOUNT_ID, Instant.now().plusSeconds(600));
        when(userAccounts.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(tokens.findByUserAccountIdAndUsedFalse(ACCOUNT_ID)).thenReturn(List.of(other));

        service.resetPassword(rawTokenFromLink(), "nuova-password-lunga");

        assertThat(current.isUsed()).isTrue();
        assertThat(other.isUsableAt(Instant.now())).isFalse();
    }

    @Test
    void expiredTokenIsRejected() {
        PasswordResetToken token = requestAndCaptureToken();
        ReflectionTestUtils.setField(token, "expiresAt", Instant.now().minusSeconds(1));

        assertThatThrownBy(() -> service.resetPassword(rawTokenFromLink(), "nuova-password-lunga"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(encoder.matches(CURRENT, account.getPasswordHash())).isTrue();
    }

    @Test
    void usedTokenIsRejected() {
        PasswordResetToken token = requestAndCaptureToken();
        token.markUsed();

        assertThatThrownBy(() -> service.resetPassword(rawTokenFromLink(), "nuova-password-lunga"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void invalidNewPasswordKeepsTokenUsable() {
        PasswordResetToken token = requestAndCaptureToken();
        when(userAccounts.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> service.resetPassword(rawTokenFromLink(), "corta"))
            .isInstanceOf(IllegalArgumentException.class);

        assertThat(token.isUsed()).isFalse();
    }

    @Test
    void revokedAccountGetsNoResetLink() {
        account.revoke("amministratore-account", Instant.now());
        when(userAccounts.findByUsernameOrEmail("banco@example.org")).thenReturn(Optional.of(account));

        service.requestReset("banco@example.org");

        verifyNoInteractions(tokens, resetLinkSender);
    }

    /** Richiede un reset per l'account di prova e restituisce il token salvato. */
    private PasswordResetToken requestAndCaptureToken() {
        when(userAccounts.findByUsernameOrEmail("banco@example.org")).thenReturn(Optional.of(account));
        service.requestReset("banco@example.org");
        ArgumentCaptor<PasswordResetToken> captor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokens).save(captor.capture());
        PasswordResetToken token = captor.getValue();
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(token));
        return token;
    }

    private String rawTokenFromLink() {
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(resetLinkSender).send(eq("banco@example.org"), captor.capture());
        return captor.getValue().substring(LINK_PREFIX.length());
    }
}
