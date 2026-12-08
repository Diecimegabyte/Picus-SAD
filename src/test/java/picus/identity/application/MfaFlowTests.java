package picus.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import picus.identity.api.MfaLoginCompletion;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@SpringBootTest
@AutoConfigureMockMvc
class MfaFlowTests {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserAccountRepository userAccounts;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    MfaService mfa;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void passwordAloneCannotEnterRequiredRoleArea() throws Exception {
        String username = createMfaAccount();
        MvcResult login = mockMvc.perform(formLogin().user(username).password("long-test-password"))
                .andExpect(redirectedUrl("/mfa/verify"))
                .andReturn();

        SecurityContext persisted = (SecurityContext) login.getRequest().getSession(false)
                .getAttribute(org.springframework.security.web.context.HttpSessionSecurityContextRepository
                        .SPRING_SECURITY_CONTEXT_KEY);
        assertThat(persisted.getAuthentication().getAuthorities())
                .extracting(authority -> authority.getAuthority()).containsExactly("MFA_PENDING");
        mockMvc.perform(get("/banco").session((MockHttpSession) login.getRequest().getSession(false)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/mfa"));
    }

    @Test
    void firstEnrollmentShowsRecoveryCodesBeforeOpeningTheArea() throws Exception {
        String username = createAccount();
        MockHttpSession session = (MockHttpSession) mockMvc.perform(
                        formLogin().user(username).password("long-test-password"))
                .andExpect(redirectedUrl("/mfa"))
                .andReturn().getRequest().getSession(false);
        mockMvc.perform(get("/mfa").session(session)).andExpect(status().isOk());
        String setupSecret = (String) session.getAttribute(MfaLoginCompletion.PENDING_SETUP_SECRET);
        String code = MfaTotp.codeAt(setupSecret, Instant.now().getEpochSecond() / 30);

        mockMvc.perform(post("/mfa/enroll").session(session).with(csrf()).param("code", code))
                .andExpect(redirectedUrl("/account/mfa/recovery"));
        String recoveryCode = ((java.util.List<?>) session.getAttribute(MfaLoginCompletion.RECOVERY_CODES))
                .getFirst().toString();
        mockMvc.perform(get("/banco").session(session))
                .andExpect(redirectedUrl("/account/mfa/recovery"));
        mockMvc.perform(get("/account/mfa/recovery").session(session))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString(recoveryCode)));
        mockMvc.perform(get("/banco").session(session))
                .andExpect(authenticated().withUsername(username));
    }

    @Test
    void firstEnrollmentRecoveryAndRequiredPasswordChangeCompleteBeforeAreaAccess() throws Exception {
        String username = createAccount(true);
        MockHttpSession session = (MockHttpSession) mockMvc.perform(
                        formLogin().user(username).password("long-test-password"))
                .andExpect(redirectedUrl("/mfa"))
                .andReturn().getRequest().getSession(false);
        mockMvc.perform(get("/mfa").session(session)).andExpect(status().isOk());
        String secret = (String) session.getAttribute(MfaLoginCompletion.PENDING_SETUP_SECRET);
        String code = MfaTotp.codeAt(secret, Instant.now().getEpochSecond() / 30);

        mockMvc.perform(post("/mfa/enroll").session(session).with(csrf()).param("code", code))
                .andExpect(redirectedUrl("/account/mfa/recovery"));
        mockMvc.perform(get("/banco").session(session))
                .andExpect(redirectedUrl("/account/mfa/recovery"));
        mockMvc.perform(get("/account/mfa/recovery").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(post("/account/mfa/recovery/continue").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/banco").session(session))
                .andExpect(redirectedUrl("/account/password"));
        mockMvc.perform(post("/account/password").session(session).with(csrf())
                        .param("currentPassword", "long-test-password")
                        .param("newPassword", "new-long-test-password")
                        .param("confirmPassword", "new-long-test-password"))
                .andExpect(redirectedUrl("/login?passwordChanged"));

        MockHttpSession newSession = (MockHttpSession) mockMvc.perform(
                        formLogin().user(username).password("new-long-test-password"))
                .andExpect(redirectedUrl("/mfa/verify"))
                .andReturn().getRequest().getSession(false);
        String enrolledSecret = mfa.findAccount(username).mfaSecretForVerification();
        String validCode = MfaTotp.codeAt(enrolledSecret, Instant.now().getEpochSecond() / 30);
        mockMvc.perform(post("/mfa/verify").session(newSession).with(csrf()).param("code", validCode))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/banco").session(newSession))
                .andExpect(authenticated().withUsername(username));
    }

    @Test
    void optCanEnableMfaFromTheAccountProfile() throws Exception {
        String username = "optional-mfa-" + UUID.randomUUID();
        userAccounts.save(new UserAccount(
                username,
                username + "@picus.example",
                passwordEncoder.encode("long-test-password"),
                Role.OPERATORE_OPT,
                UUID.randomUUID(),
                false));
        MockHttpSession session = (MockHttpSession) mockMvc.perform(
                        formLogin().user(username).password("long-test-password"))
                .andExpect(redirectedUrl("/opt"))
                .andReturn().getRequest().getSession(false);
        mockMvc.perform(get("/account/mfa").session(session)).andExpect(status().isOk());
        String setupSecret = (String) session.getAttribute(MfaLoginCompletion.PENDING_SETUP_SECRET);
        String code = MfaTotp.codeAt(setupSecret, Instant.now().getEpochSecond() / 30);

        mockMvc.perform(post("/mfa/enroll").session(session).with(csrf()).param("code", code))
                .andExpect(redirectedUrl("/account/mfa/recovery"));

        assertThat(mfa.findAccount(username).isMfaEnabled()).isTrue();
        mockMvc.perform(get("/account/mfa/recovery").session(session))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("Codici di recupero")));
    }

    @Test
    void validTotpCompletesAuthentication() throws Exception {
        String username = createMfaAccount();
        String secret = mfa.findAccount(username).mfaSecretForVerification();
        MockHttpSession session = (MockHttpSession) mockMvc.perform(
                        formLogin().user(username).password("long-test-password"))
                .andExpect(redirectedUrl("/mfa/verify"))
                .andReturn().getRequest().getSession(false);
        String code = MfaTotp.codeAt(secret, Instant.now().getEpochSecond() / 30);

        mockMvc.perform(post("/mfa/verify").session(session).with(csrf()).param("code", code))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/banco").session(session))
                .andExpect(authenticated().withUsername(username));
    }

    @Test
    void fifthInvalidTotpBlocksFurtherAttempts() throws Exception {
        String username = createMfaAccount();
        MockHttpSession session = (MockHttpSession) mockMvc.perform(
                        formLogin().user(username).password("long-test-password"))
                .andExpect(redirectedUrl("/mfa/verify"))
                .andReturn().getRequest().getSession(false);

        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(post("/mfa/verify").session(session).with(csrf()).param("code", "not-a-code"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/mfa/verify?error"));
        }

        String secret = mfa.findAccount(username).mfaSecretForVerification();
        String validCode = MfaTotp.codeAt(secret, Instant.now().getEpochSecond() / 30);
        mockMvc.perform(post("/mfa/verify").session(session).with(csrf()).param("code", validCode))
                .andExpect(redirectedUrl("/mfa/verify?error"))
                .andExpect(status().is3xxRedirection());
        assertThat(mfa.verify(username, validCode)).isEqualTo(MfaVerificationResult.LOCKED);
    }

    @Test
    void setupRecoveryCodeWorksOnce() {
        String username = createAccount();
        String secret = MfaTotp.newSecret();
        String code = MfaTotp.codeAt(secret, Instant.now().getEpochSecond() / 30);

        var enrollment = mfa.confirmEnrollment(username, secret, code);

        assertThat(enrollment.enrolled()).isTrue();
        String recoveryCode = enrollment.recoveryCodes().getFirst();
        assertThat(mfa.verify(username, recoveryCode)).isEqualTo(MfaVerificationResult.SUCCESS);
        assertThat(mfa.verify(username, recoveryCode)).isEqualTo(MfaVerificationResult.INVALID);
    }

    @Test
    void storedTotpSecretIsEncrypted() {
        String username = createMfaAccount();
        String plainSecret = mfa.findAccount(username).mfaSecretForVerification();

        String stored = jdbc.queryForObject(
                "select mfa_secret from user_accounts where username = ?", String.class, username);

        assertThat(stored).startsWith("enc:v1:").doesNotContain(plainSecret);
    }

    @Test
    void administratorResetRequiresOneTimeAuthorizationAndIsAudited() throws Exception {
        String username = createOptionalMfaAccount();
        UserAccount target = mfa.findAccount(username);
        MockHttpSession session = (MockHttpSession) mockMvc.perform(
                        formLogin().user("amministratore-account").password("picus-demo"))
                .andReturn().getRequest().getSession(false);
        mockMvc.perform(get("/admin").session(session)).andExpect(status().isOk());

        MvcResult reset = mockMvc.perform(post("/admin/accounts/{id}/mfa/reset", target.getId())
                        .session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andReturn();

        assertThat(mfa.findAccount(username).isMfaEnabled()).isFalse();
        assertThat(mfa.status(username).reactivationRequired()).isTrue();
        assertThat(jdbc.queryForObject(
                "select count(*) from audit_events where event_type = ? and target_id = ?",
                Integer.class, "ACCOUNT_MFA_AZZERATO", target.getId().toString())).isEqualTo(1);

        String authorizationCode = (String) reset.getFlashMap().get("mfaResetAuthorization");
        assertThat(authorizationCode).isNotBlank();
        MockHttpSession pending = (MockHttpSession) mockMvc.perform(
                        formLogin().user(username).password("long-test-password"))
                .andExpect(redirectedUrl("/mfa"))
                .andReturn().getRequest().getSession(false);
        mockMvc.perform(get("/mfa").session(pending))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.view()
                        .name("identity/mfa-reactivate"));
        mockMvc.perform(post("/mfa/reactivate").session(pending).with(csrf())
                        .param("authorizationCode", "invalid"))
                .andExpect(redirectedUrl("/mfa?reactivationError"));
        mockMvc.perform(post("/mfa/reactivate").session(pending).with(csrf())
                        .param("authorizationCode", authorizationCode))
                .andExpect(redirectedUrl("/mfa"));
        assertThat(mfa.authorizeReactivation(username, authorizationCode)).isFalse();

        mockMvc.perform(get("/mfa").session(pending))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.view()
                        .name("identity/mfa-setup"));
        String setupSecret = (String) pending.getAttribute(MfaLoginCompletion.PENDING_SETUP_SECRET);
        String code = MfaTotp.codeAt(setupSecret, Instant.now().getEpochSecond() / 30);
        mockMvc.perform(post("/mfa/enroll").session(pending).with(csrf()).param("code", code))
                .andExpect(redirectedUrl("/account/mfa/recovery"));
        assertThat(mfa.status(username).enabled()).isTrue();
        assertThat(mfa.status(username).reactivationRequired()).isFalse();
    }

    @Test
    void administratorCannotResetTheirOwnSecondFactor() {
        String username = "self-mfa-admin-" + UUID.randomUUID();
        UserAccount account = new UserAccount(
                username, username + "@picus.example", "password-hash",
                Role.AMMINISTRATORE_ACCOUNT, null, false);
        account.enableMfa(MfaTotp.newSecret(), "recovery-hash");
        userAccounts.save(account);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        username, null, List.of(new SimpleGrantedAuthority("ROLE_AMMINISTRATORE_ACCOUNT"))));

        try {
            assertThatThrownBy(() -> mfa.reset(account.getId(), username))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Non puoi azzerare il tuo secondo fattore.");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void totpMatchesRfc6238SixDigitExample() {
        String secret = MfaTotp.base32("12345678901234567890".getBytes(java.nio.charset.StandardCharsets.US_ASCII));

        assertThat(MfaTotp.matchingStep(secret, "287082", Instant.ofEpochSecond(59), -1)).isEqualTo(1);
        assertThat(MfaTotp.matchingStep(secret, "287083", Instant.ofEpochSecond(59), -1)).isEqualTo(-1);
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"));
            assertThat(MfaTotp.matchingStep(secret, "287082", Instant.ofEpochSecond(59), -1)).isEqualTo(1);
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void setupQrEncodesAStandardAuthenticatorProvisioningUri() throws Exception {
        String username = createAccount();
        MockHttpSession session = (MockHttpSession) mockMvc.perform(
                        formLogin().user(username).password("long-test-password"))
                .andExpect(redirectedUrl("/mfa"))
                .andReturn().getRequest().getSession(false);
        MvcResult setup = mockMvc.perform(get("/mfa").session(session)).andExpect(status().isOk()).andReturn();
        String qrImage = (String) setup.getModelAndView().getModel().get("qrImage");
        var image = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(qrImage)));
        int[] luminances = new int[image.getWidth() * image.getHeight()];
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                luminances[y * image.getWidth() + x] =
                        (((rgb >> 16) & 0xff) + ((rgb >> 8) & 0xff) + (rgb & 0xff)) / 3;
            }
        }
        var source = new com.google.zxing.RGBLuminanceSource(image.getWidth(), image.getHeight(), luminances);
        String payload = new com.google.zxing.qrcode.QRCodeReader().decode(
                new com.google.zxing.BinaryBitmap(new com.google.zxing.common.HybridBinarizer(source))).getText();

        assertThat(payload).startsWith("otpauth://totp/PICUS%3A" + username)
                .contains("secret=" + session.getAttribute(MfaLoginCompletion.PENDING_SETUP_SECRET))
                .contains("issuer=PICUS")
                .contains("algorithm=SHA1")
                .contains("digits=6")
                .contains("period=30");
    }

    private String createMfaAccount() {
        String username = createAccount();
        UserAccount account = userAccounts.findByUsernameOrEmail(username).orElseThrow();
        String secret = MfaTotp.newSecret();
        account.enableMfa(secret, "reserved-recovery-hash");
        userAccounts.save(account);
        return username;
    }

    private String createOptionalMfaAccount() {
        String username = "reset-optional-mfa-" + UUID.randomUUID();
        UserAccount account = new UserAccount(
                username,
                username + "@picus.example",
                passwordEncoder.encode("long-test-password"),
                Role.OPERATORE_OPT,
                UUID.randomUUID(),
                false);
        account.enableMfa(MfaTotp.newSecret(), "reserved-recovery-hash");
        userAccounts.save(account);
        return username;
    }

    private String createAccount() {
        return createAccount(false);
    }

    private String createAccount(boolean passwordChangeRequired) {
        String username = "mfa-" + UUID.randomUUID();
        userAccounts.save(new UserAccount(
                username,
                username + "@picus.example",
                passwordEncoder.encode("long-test-password"),
                Role.OPERATORE_BANCO,
                null,
                passwordChangeRequired));
        return username;
    }
}
