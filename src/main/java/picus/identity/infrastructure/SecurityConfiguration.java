package picus.identity.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

/**
 * Configurazione di Spring Security della base tecnica. Approccio di autenticazione e autorizzazione
 * in {@code docs/adr/ADR-005-approccio-di-autenticazione.md}.
 *
 * <p>Ogni richiesta richiede il login con la pagina {@code /login} di PICUS. Le pagine {@code /login} e
 * {@code /password-reset} sono pubbliche, così chi ha dimenticato la password può reimpostarla. Gli utenti
 * sono nel database e vengono caricati da {@link DatabaseUserDetailsService}. Gli account demo sono
 * creati da {@link DemoUsersInitializer}, con la password della proprietà
 * {@code picus.security.demo-password}. Le aree operative sono protette per ruolo (US-03).
 * Chi deve ancora cambiare la password al primo accesso viene reindirizzato a {@code /account/password}.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    /**
     * Login obbligatorio su ogni richiesta, con la pagina di accesso di PICUS. Le pagine di login e di
     * reset della password sono pubbliche. Le aree operative seguono la matrice ruolo-funzione (ADR-005, US-03).
     */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/login", "/password-reset", "/password-reset/**").permitAll()
                // Stile e font servono anche alla pagina di login.
                .requestMatchers("/css/**", "/fonts/**").permitAll()
                .requestMatchers("/admin", "/admin/**").hasRole("AMMINISTRATORE_ACCOUNT")
                .requestMatchers("/banco", "/banco/**").hasRole("OPERATORE_BANCO")
                .requestMatchers("/opt", "/opt/**").hasRole("OPERATORE_OPT")
                .requestMatchers("/operatore").hasRole("OPERATORE_PAGATO_DAL_BANCO")
                // Nessun accesso alle richieste finché non esistono proposte indirizzate al candidato.
                .requestMatchers("/operatore/**").denyAll()
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login")
                .successHandler(new OptHomeAuthenticationSuccessHandler()).permitAll())
            .logout(Customizer.withDefaults())
            .addFilterAfter(new PasswordChangeRequiredFilter(), AuthorizationFilter.class)
            .build();
    }

    /** Hash delle password con BCrypt, con il formato delegante di Spring Security. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
