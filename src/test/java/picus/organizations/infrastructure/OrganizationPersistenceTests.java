package picus.organizations.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationKind;
import picus.organizations.domain.OrganizationRepository;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:organizations-persistence")
@Transactional
class OrganizationPersistenceTests {

    @Autowired
    OrganizationRepository organizations;

    @Autowired
    EntityManager entityManager;

    @Test
    void savedOrganizationCanBeRetrievedById() {

        // Creiamo un'organizzazione
        Organization organization = new Organization(
            "Cooperativa Sociale Demo",
            "063049",
            "Napoli",
            "Via Roma 10",
            "DEMO123456789",
            "Mario Rossi",
            OrganizationKind.OPT
        );

        // La salviamo nel database
        Organization saved = organizations.save(organization);

        entityManager.flush();

        UUID id = saved.getId();

        // Svuotiamo la cache di primo livello di JPA
        entityManager.clear();

        // Recuperiamo nuovamente l'organizzazione
        Organization retrieved = organizations.findById(id).orElseThrow();

        // Verifichiamo che i dati siano stati conservati
        assertThat(retrieved.getId()).isEqualTo(id);
        assertThat(retrieved.getName())
            .isEqualTo("Cooperativa Sociale Demo");
        assertThat(retrieved.getMunicipalityCode()).isEqualTo("063049");
        assertThat(retrieved.getMunicipality()).isEqualTo("Napoli");
        assertThat(retrieved.getAddress()).isEqualTo("Via Roma 10");
        assertThat(retrieved.getTaxCode()).isEqualTo("DEMO123456789");
        assertThat(retrieved.getContactPerson()).isEqualTo("Mario Rossi");
        assertThat(retrieved.getType()).isEqualTo(OrganizationKind.OPT);

        assertThat(organizations.existsById(id)).isTrue();
    }

    @Test
    void nonexistentOrganizationIsNotFound() {
        assertThat(organizations.findById(UUID.randomUUID())).isEmpty();
        assertThat(organizations.existsById(UUID.randomUUID())).isFalse();
    }
}