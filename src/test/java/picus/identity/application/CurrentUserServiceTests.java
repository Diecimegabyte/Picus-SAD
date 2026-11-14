package picus.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import picus.identity.api.CurrentUser;
import picus.identity.api.UserRole;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTests {

    private static final UUID ORGANIZATION = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Mock
    UserAccountRepository userAccounts;

    @InjectMocks
    CurrentUserService service;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatedOperatoreOptHasRoleAndOrganization() {
        authenticateAs("operatore-opt");
        when(userAccounts.findByUsernameOrEmail("operatore-opt")).thenReturn(Optional.of(
            new UserAccount("operatore-opt", "opt@example.org", "{bcrypt}hash", Role.OPERATORE_OPT, ORGANIZATION, false)));

        CurrentUser user = service.currentUser();

        assertThat(user.username()).isEqualTo("operatore-opt");
        assertThat(user.role()).isEqualTo(UserRole.OPERATORE_OPT);
        assertThat(user.organizationId()).isEqualTo(ORGANIZATION);
    }

    @Test
    void authenticatedOperatoreBancoHasNoOrganization() {
        authenticateAs("operatore-banco");
        when(userAccounts.findByUsernameOrEmail("operatore-banco")).thenReturn(Optional.of(
            new UserAccount("operatore-banco", "banco@example.org", "{bcrypt}hash", Role.OPERATORE_BANCO, null, false)));

        CurrentUser user = service.currentUser();

        assertThat(user.role()).isEqualTo(UserRole.OPERATORE_BANCO);
        assertThat(user.organizationId()).isNull();
    }

    @Test
    void withoutAuthenticationThrows() {
        assertThatThrownBy(() -> service.currentUser())
            .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    void anonymousTokenThrows() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
            "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        assertThatThrownBy(() -> service.currentUser())
            .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    void everyDomainRoleMapsToApiUserRoleWithSameName() {
        assertThat(Role.values()).hasSameSizeAs(UserRole.values());
        Arrays.stream(Role.values())
            .forEach(role -> assertThat(UserRole.valueOf(role.name())).isNotNull());
    }

    private void authenticateAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(username, null, List.of()));
    }
}
