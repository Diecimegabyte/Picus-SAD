package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

class BootstrapAdminInitializerTests {

    @Test
    void doesNothingWhenPropertiesAreUnset() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);

        BootstrapAdminInitializer initializer = new BootstrapAdminInitializer(repository, encoder, "", "", "");
        initializer.run(new DefaultApplicationArguments());

        verify(repository, never()).save(any());
    }

    @Test
    void failsFastWhenConfigurationIsIncompleteAndNoAdminExists() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(repository.findByRoleInOrderByUsernameAsc(List.of(Role.AMMINISTRATORE_ACCOUNT))).thenReturn(List.of());

        BootstrapAdminInitializer initializer =
                new BootstrapAdminInitializer(repository, encoder, "admin-iniziale", "", "PasswordSicura123!");

        assertThatThrownBy(() -> initializer.run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class);
        verify(encoder, never()).encode(any());
        verify(repository, never()).save(any());
    }

    @Test
    void ignoresPartialResidualConfigurationWhenAnAccountAdministratorAlreadyExists() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        UserAccount existingAdmin = new UserAccount(
                "admin-esistente", "admin@picus.example", "hash", Role.AMMINISTRATORE_ACCOUNT, null, false);
        when(repository.findByRoleInOrderByUsernameAsc(List.of(Role.AMMINISTRATORE_ACCOUNT)))
                .thenReturn(List.of(existingAdmin));

        BootstrapAdminInitializer initializer =
                new BootstrapAdminInitializer(repository, encoder, "admin-residuo", "", "");
        initializer.run(new DefaultApplicationArguments());

        verify(encoder, never()).encode(any());
        verify(repository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "corta12345",
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
            "àààààààààààààààààààààààààààààààààààààààà"
    })
    void rejectsPasswordViolatingAdr005LengthRulesBeforeHashingOrSaving(String invalidPassword) {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(repository.findByRoleInOrderByUsernameAsc(List.of(Role.AMMINISTRATORE_ACCOUNT))).thenReturn(List.of());

        BootstrapAdminInitializer initializer = new BootstrapAdminInitializer(
                repository, encoder, "admin-iniziale", "admin@picus.example", invalidPassword);

        assertThatThrownBy(() -> initializer.run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalArgumentException.class);
        verify(encoder, never()).encode(any());
        verify(repository, never()).save(any());
    }

    @Test
    void createsFirstAccountAdministratorWithPasswordChangeRequiredWhenNoneExists() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(repository.findByRoleInOrderByUsernameAsc(List.of(Role.AMMINISTRATORE_ACCOUNT))).thenReturn(List.of());
        when(encoder.encode("PasswordSicura123!")).thenReturn("$2a$10$encodedHash");
        when(repository.save(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BootstrapAdminInitializer initializer = new BootstrapAdminInitializer(
                repository, encoder, "Admin-Iniziale", "Admin@Picus.Example", "PasswordSicura123!");
        initializer.run(new DefaultApplicationArguments());

        ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
        verify(repository).save(captor.capture());
        UserAccount created = captor.getValue();
        assertThat(created.getUsername()).isEqualTo("admin-iniziale");
        assertThat(created.getEmail()).isEqualTo("admin@picus.example");
        assertThat(created.getPasswordHash()).isEqualTo("$2a$10$encodedHash");
        assertThat(created.getRole()).isEqualTo(Role.AMMINISTRATORE_ACCOUNT);
        assertThat(created.getOrganizationId()).isNull();
        assertThat(created.isPasswordChangeRequired()).isTrue();
        assertThat(created.getCreatedBy()).isEqualTo("system");
        assertThat(created.getCreatedAt()).isNotNull();
    }

    @Test
    void skipsCreationWhenAnAccountAdministratorAlreadyExists() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        UserAccount existingAdmin = new UserAccount(
                "admin-esistente", "admin@picus.example", "hash", Role.AMMINISTRATORE_ACCOUNT, null, false);
        when(repository.findByRoleInOrderByUsernameAsc(List.of(Role.AMMINISTRATORE_ACCOUNT)))
                .thenReturn(List.of(existingAdmin));

        BootstrapAdminInitializer initializer = new BootstrapAdminInitializer(
                repository, encoder, "admin-iniziale", "altro@picus.example", "PasswordSicura123!");
        initializer.run(new DefaultApplicationArguments());

        verify(repository, never()).save(any());
    }
}