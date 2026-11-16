package picus.identity.infrastructure;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/**
 * Carica gli utenti dal database per il login di Spring Security (ADR-005).
 *
 * <p>Il login accetta username o email. Il nome del principal è sempre lo username canonico,
 * anche quando l'utente è entrato con l'email.
 */
@Component
@RequiredArgsConstructor
class DatabaseUserDetailsService implements UserDetailsService {

    private final UserAccountRepository userAccounts;

    /**
     * Cerca l'account per username o email e lo converte in {@link UserDetails}.
     *
     * @param usernameOrEmail username o email inseriti al login
     * @return i dettagli dell'utente, con lo username canonico come nome
     * @throws UsernameNotFoundException se non esiste un account con quel nome o email
     */
    @Override
    public UserDetails loadUserByUsername(String usernameOrEmail) throws UsernameNotFoundException {
        UserAccount account = userAccounts.findByUsernameOrEmail(usernameOrEmail)
            .orElseThrow(() -> new UsernameNotFoundException("Credenziali non valide"));
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + account.getRole().name()));
        if (account.isPasswordChangeRequired()) {
            authorities.add(new SimpleGrantedAuthority(PasswordChangeRequiredFilter.AUTHORITY));
        }
        UserDetails delegate = User.withUsername(account.getUsername())
    .password(account.getPasswordHash())
    .authorities(authorities)
    .disabled(!account.isActive())
    .build();

    return new DatabaseUserPrincipal(delegate);
    }
}
