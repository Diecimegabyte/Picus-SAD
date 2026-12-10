package picus.identity.infrastructure;

import java.security.Principal;
import java.util.Map;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.web.ServerProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.annotation.web.configurers.SessionManagementConfigurer;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.PortMapperImpl;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.HeaderWriterFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import picus.identity.domain.LoginAttempts;
import picus.identity.domain.UserAccountRepository;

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
 *
 * <p>Include hardening di sessione (migrazione ID al login, limite sessioni concorrenti, cookie HttpOnly/SameSite)
 * e header HTTP di sicurezza ({@code Content-Security-Policy}, {@code X-Frame-Options: DENY},
 * {@code Referrer-Policy}, {@code Permissions-Policy}) (#176).
 *
 * <p>Contro le richieste abusive (#157): dopo troppi accessi falliti per la stessa coppia username e IP l'accesso è
 * bloccato per un po' ({@link LoginAttemptsFilter}); il limite generale per IP sta in {@link RequestRateLimitFilter}.
 * Con {@code picus.security.require-https=true} ogni richiesta HTTP viene rimandata a HTTPS ({@link HttpsConfiguration}).
 *
 * <p>I servizi della gestione account ripetono il controllo del ruolo con {@code @PreAuthorize} (US-01,
 * QS-02). Ogni accesso negato viene registrato nel log con il riferimento tecnico dell'account e
 * l'indirizzo richiesto, senza esporre username (QS-02, QS-03).
 */
@Slf4j
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfiguration {

    public static final String CONTENT_SECURITY_POLICY =
            "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; "
                    + "font-src 'self'; object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'";

    public static final String PERMISSIONS_POLICY =
            "camera=(), microphone=(), geolocation=(), payment=(), usb=()";

    /**
     * Login obbligatorio su ogni richiesta, con la pagina di accesso di PICUS. Le pagine di login e di
     * reset della password sono pubbliche. Le aree operative seguono la matrice ruolo-funzione (ADR-005, US-03).
     */
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectProvider<UserAccountRepository> userAccounts,
            ObjectProvider<LoginAttempts> loginAttemptsProvider,
            ObjectProvider<ServerProperties> serverProperties,
            ObjectProvider<RequestRateLimiter> requestRateLimiter,
            @Value("${picus.security.require-https:false}") boolean requireHttps,
            @Value("${picus.security.http-redirect-port:0}") int httpRedirectPort) throws Exception {
        if (requireHttps) {
            // HTTP -> HTTPS (#157). Con il TLS in Spring Boot la porta HTTP aggiuntiva rimanda a server.port;
            // dietro un proxy fidato vale X-Forwarded-Proto (server.forward-headers-strategy: native).
            http.redirectToHttps(Customizer.withDefaults());
            ServerProperties server = serverProperties.getIfAvailable();
            if (httpRedirectPort > 0 && server != null && server.getPort() != null && server.getPort() > 0) {
                PortMapperImpl ports = new PortMapperImpl();
                ports.setPortMappings(Map.of(String.valueOf(httpRedirectPort), String.valueOf(server.getPort())));
                http.portMapper(mapper -> mapper.portMapper(ports));
            }
        }
        http
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/login", "/password-reset", "/password-reset/**").permitAll()
                // Pagina di benvenuto pubblica: statica, senza dati (DESIGN.md). "/" porta gli utenti autenticati alla loro area.
                .requestMatchers("/", "/benvenuto", "/privacy").permitAll()
                // Pagina di errore pubblica: se fosse protetta, un 404 prima dell'accesso verrebbe salvato e mostrato dopo il login.
                .requestMatchers("/error").permitAll()
                // Stile e font servono anche alla pagina di login.
                .requestMatchers("/css/**", "/js/**", "/fonts/**", "/img/**").permitAll()
                .requestMatchers("/admin", "/admin/**").hasRole("AMMINISTRATORE_ACCOUNT")
                .requestMatchers("/demo/mail", "/demo/mail/**").hasRole("AMMINISTRATORE_ACCOUNT")
                .requestMatchers("/banco", "/banco/**").hasRole("OPERATORE_BANCO")
                .requestMatchers("/opt", "/opt/**").hasRole("OPERATORE_OPT")
                .requestMatchers("/operatore", "/operatore/proposals", "/operatore/proposals/**", "/operatore/assigned/**", "/operatore/appointments", "/operatore/notifications", "/operatore/notifications/**", "/operatore/history",
                    "/operatore/reporting/sheet", "/operatore/reporting/sheet/**").hasRole("OPERATORE_PAGATO_DAL_BANCO")
                .requestMatchers("/operatore/**").denyAll()
                // Area comunicazioni dei destinatari (ADR-010 §4): solo OPT e operatori.
                .requestMatchers("/communications", "/communications/**").hasAnyRole("OPERATORE_OPT", "OPERATORE_PAGATO_DAL_BANCO")
                .anyRequest().authenticated())
            .formLogin(form -> {
                form.loginPage("/login").successHandler(new RoleHomeAuthenticationSuccessHandler()).permitAll();
                // Blocco dopo troppi accessi falliti per username e IP, prima del controllo della password (#157).
                // Assente solo nei test a fette (@WebMvcTest), che non caricano gli application service.
                loginAttemptsProvider.ifAvailable(loginAttempts -> {
                    form.successHandler(LoginAttemptsRecorder.recordingSuccess(
                            loginAttempts, new RoleHomeAuthenticationSuccessHandler()))
                        .failureHandler(LoginAttemptsRecorder.recordingFailures(loginAttempts));
                    http.addFilterBefore(new LoginAttemptsFilter(loginAttempts), UsernamePasswordAuthenticationFilter.class);
                });
            })
            .requestCache(cache -> cache.requestCache(areaPagesOnly()))
            .logout(Customizer.withDefaults())
            .sessionManagement(session -> session
                .sessionFixation(SessionManagementConfigurer.SessionFixationConfigurer::changeSessionId)
                .maximumSessions(2).expiredUrl("/login?expired"))
            .headers(headers -> headers
                .frameOptions(HeadersConfigurer.FrameOptionsConfig::deny)
                .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                .referrerPolicy(referrer -> referrer.policy(
                        ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .permissionsPolicyHeader(permissions -> permissions.policy(PERMISSIONS_POLICY)))
            .exceptionHandling(exceptions -> exceptions.accessDeniedHandler(loggingAccessDeniedHandler(userAccounts)))
            .addFilterAfter(new PasswordChangeRequiredFilter(), AuthorizationFilter.class);

        // Limite per IP (#157): dopo HeaderWriterFilter, così il 429 riceve HSTS e gli altri header di sicurezza, e
        // prima di CSRF e autenticazione. Con HTTPS obbligatorio le richieste HTTP sono già state rimandate a HTTPS.
        requestRateLimiter.ifAvailable(limiter ->
                http.addFilterAfter(new RequestRateLimitFilter(limiter, requireHttps), HeaderWriterFilter.class));

        userAccounts.ifAvailable(repository ->
            http.addFilterBefore(new ActiveAccountFilter(repository), AuthorizationFilter.class));

        return http.build();
    }

    /** Notifica a Spring Security la creazione/distruzione delle sessioni HTTP per il limite concorrente (#176). */
    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    /**
     * Dopo l'accesso si torna alla pagina chiesta solo se è una pagina delle aree. Le richieste automatiche del browser
     * (per esempio {@code /.well-known/...} di Chrome con gli strumenti per sviluppatori aperti), i file statici e
     * {@code /error} non vengono salvati: prima portavano a una pagina 404 subito dopo il login (#149).
     */
    private static RequestCache areaPagesOnly() {
        HttpSessionRequestCache cache = new HttpSessionRequestCache();
        cache.setRequestMatcher(new OrRequestMatcher(Stream.of("/banco/**", "/opt/**", "/operatore/**", "/admin/**", "/communications/**")
            .map(pattern -> (RequestMatcher) PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, pattern))
            .toList()));
        return cache;
    }

    /** Hash delle password con BCrypt, con il formato delegante di Spring Security. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** Registra l'accesso negato (QS-02) con il riferimento tecnico dell'account senza username (QS-03). */
    private static AccessDeniedHandler loggingAccessDeniedHandler(ObjectProvider<UserAccountRepository> userAccounts) {
        AccessDeniedHandlerImpl delegate = new AccessDeniedHandlerImpl();
        return (request, response, exception) -> {
            String actorRef = resolveActorReference(request.getUserPrincipal(), userAccounts.getIfAvailable());
            log.warn("Accesso negato a {} {} (riferimento utente: {})",
                    request.getMethod(), request.getRequestURI(), actorRef);
            delegate.handle(request, response, exception);
        };
    }

    private static String resolveActorReference(Principal principal, UserAccountRepository repository) {
        if (principal == null) {
            return "anonimo";
        }
        if (repository != null) {
            return repository.findByUsernameOrEmail(principal.getName())
                    .map(account -> account.getId().toString())
                    .orElse("autenticato");
        }
        return "autenticato";
    }
}