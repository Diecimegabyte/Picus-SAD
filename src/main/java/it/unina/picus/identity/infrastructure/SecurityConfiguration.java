package it.unina.picus.identity.infrastructure;

import it.unina.picus.identity.api.UserRole;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configurazione di Spring Security della base tecnica. Approccio di autenticazione e autorizzazione
 * in {@code docs/adr/ADR-005-approccio-di-autenticazione.md}.
 *
 * <p>Oggi ogni richiesta richiede il login con un form predefinito di Spring Security. Gli utenti
 * sono in memoria: utenti demo provvisori, sostituiti dagli utenti a database con US-02 (ADR-005).
 * La password dei demo arriva dalla proprietà {@code picus.security.demo-password}, impostata per la
 * sola demo locale in {@code application.yml}.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    /** Login obbligatorio su ogni richiesta. Le regole per ruolo arrivano con US-02 e US-03 (ADR-005). */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
            .formLogin(Customizer.withDefaults())
            .logout(Customizer.withDefaults())
            .build();
    }

    /** Hash delle password con BCrypt, con il formato delegante di Spring Security. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /**
     * Utenti demo provvisori, sostituiti dagli utenti a database con US-02 (ADR-005).
     * Un utente per ogni {@link UserRole}; username = nome del ruolo in minuscolo con trattini.
     */
    @Bean
    UserDetailsService userDetailsService(
            PasswordEncoder passwordEncoder,
            @Value("${picus.security.demo-password}") String demoPassword) {
        UserDetails[] users = Arrays.stream(UserRole.values())
            .map(role -> User.withUsername(role.name().toLowerCase().replace('_', '-'))
                .password(passwordEncoder.encode(demoPassword))
                .roles(role.name())
                .build())
            .toArray(UserDetails[]::new);
        return new InMemoryUserDetailsManager(users);
    }
}
