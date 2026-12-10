package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.EntityType;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import picus.identity.domain.DemoMailbox;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccountRepository;

/**
 * Verifica l'avvio completo dell'applicazione con il profilo {@code demo} esplicitamente
 * disattivato rispetto alla configurazione predefinita dei test (#158).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("default")
class NoDemoProfileContextTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private Environment environment;

    @Autowired
    private UserAccountRepository userAccounts;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void startsWithoutDemoBeansAccountsOrMailRouteAndLoadsOnlyCatalogMeasures() throws Exception {
        // 1. Il profilo demo imposto da src/test/resources/application.properties è disattivato.
        assertThat(environment.acceptsProfiles(Profiles.of("demo"))).isFalse();

        // 2. Il catalogo base è registrato, mentre nessun bean Demo* né DemoMailbox esiste nel contesto.
        assertThat(applicationContext.containsBean("catalogMeasuresInitializer")).isTrue();
        assertThat(applicationContext.getBeansOfType(DemoMailbox.class)).isEmpty();

        List<String> expectedAbsentDemoBeans = List.of(
                "demoUsersInitializer",
                "demoOrganizationsInitializer",
                "demoProvidersInitializer",
                "demoRecipientGroupsInitializer",
                "demoRequestHistory",
                "demoRequestsInitializer",
                "demoOfferedMeasuresInitializer",
                "demoManyOptsInitializer",
                "demoManyOptsOfferedMeasuresInitializer",
                "demoManyRequestsInitializer",
                "demoManyCommunicationsInitializer",
                "demoReportingInitializer",
                "demoSmtpServer",
                "demoMailController");
        for (String beanName : expectedAbsentDemoBeans) {
            assertThat(applicationContext.containsBean(beanName))
                    .as("Il bean demo '%s' non deve essere registrato senza profilo demo", beanName)
                    .isFalse();
        }

        List<String> registeredDemoClasses = Arrays.stream(applicationContext.getBeanDefinitionNames())
                .map(applicationContext::getType)
                .filter(Objects::nonNull)
                .filter(type -> type.getPackageName().startsWith("picus."))
                .map(Class::getSimpleName)
                .filter(name -> name.startsWith("Demo"))
                .toList();
        assertThat(registeredDemoClasses).isEmpty();

        // 3. Su un database nuovo senza variabili di bootstrap non viene creato alcun account fittizio.
        assertThat(userAccounts.findByRoleInOrderByUsernameAsc(EnumSet.allOf(Role.class))).isEmpty();

        // 4. Le 12 misure standard di catalogo (11 ministeriali + "Altro da definire") sono presenti.
        EntityType<?> measureEntity = entityManager.getMetamodel().getEntities().stream()
                .filter(entity -> entity.getName().equals("Measure") || entity.getName().equals("CatalogMeasure"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Entità misure di catalogo non trovata nel metamodello JPA"));
        Long measureCount = entityManager
                .createQuery("select count(m) from " + measureEntity.getName() + " m", Long.class)
                .getSingleResult();
        assertThat(measureCount).isEqualTo(12L);

        // 5. La rotta /demo/mail non è esposta (redirect da anonimo, 404 anche per un amministratore autenticato).
        mockMvc.perform(get("/demo/mail"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/demo/mail").with(user("admin-verifica").roles("AMMINISTRATORE_ACCOUNT")))
                .andExpect(status().isNotFound());
    }
}