package picus.organizations.application;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationType;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationKind;
import picus.organizations.domain.OrganizationRepository;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:organizations-query")
@Transactional
class OrganizationQueryServiceTests {

    @Autowired
    OrganizationQueryService service;

    @Autowired
    OrganizationRepository organizations;

    @Autowired
    EntityManager entityManager;

    @Test
    void findsOrganizationAndReturnsPublicView() {

        Organization organization = new Organization(
            "Cooperativa Sociale Demo",
            "063049",
            "Napoli",
            "Via Roma 10",
            "DEMO123456789",
            "Mario Rossi",
            OrganizationKind.OPT
        );

        Organization saved = organizations.save(organization);

        entityManager.flush();

        UUID id = saved.getId();

        entityManager.clear();

        var result = service.findById(id);

        assertThat(result).isPresent();

        var view = result.orElseThrow();

        assertThat(view.id()).isEqualTo(id);
        assertThat(view.name()).isEqualTo("Cooperativa Sociale Demo");
        assertThat(view.municipality()).isEqualTo("Napoli");
        assertThat(view.municipalityCode()).isEqualTo("063049");
        assertThat(view.type()).isEqualTo(OrganizationType.OPT);
    }

    @Test
    void checksIfOrganizationExists() {

        Organization organization = new Organization(
            "Cooperativa Demo",
            "063049",
            "Napoli",
            "Via Roma 10",
            "DEMO123456789",
            "Mario Rossi",
            OrganizationKind.OPT
        );

        Organization saved = organizations.save(organization);

        assertThat(service.exists(saved.getId())).isTrue();
        assertThat(service.exists(UUID.randomUUID())).isFalse();
    }

    @Test
    void nullAndMissingIdsReturnEmptyResults() {

        assertThat(service.findById(null)).isEmpty();
        assertThat(service.findById(UUID.randomUUID())).isEmpty();

        assertThat(service.exists(null)).isFalse();
    }

    @Test
    void findAllOptsReturnsAllRegisteredOpts() {
        Organization banco = new Organization(
            "Banco Alimentare", "063049", "Napoli", "Via Banco 1", "BANCO12345678", "Direttore Banco", OrganizationKind.BANCO
        );
        Organization opt = new Organization(
            "Parrocchia San Ciro", "063059", "Portici", "Piazza San Ciro 1", "PARROCCHIA123", "Don Giuseppe", OrganizationKind.OPT, "Parrocchia"
        );

        organizations.save(banco);
        organizations.save(opt);

        var opts = service.findAllOpts();

        assertThat(opts).isNotEmpty();
        assertThat(opts).allMatch(o -> o.type() == OrganizationType.OPT);
        assertThat(opts).anyMatch(o -> o.name().equals("Parrocchia San Ciro") && "Parrocchia".equals(o.category()));
    }
}