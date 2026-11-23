package picus.organizations.domain;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class OrganizationTests {

    @Test
    void optRegistrationDataAreStoredNormalized() {
        Organization organization = new Organization(
            "  Cooperativa Sociale Demo  ",
            " 063049 ",
            " Napoli ",
            " Via Roma 10 ",
            " demo123456789 ",
            " Mario Rossi ",
            OrganizationKind.OPT
        );

        assertThat(organization.getName())
            .isEqualTo("Cooperativa Sociale Demo");

        assertThat(organization.getMunicipalityCode())
            .isEqualTo("063049");

        assertThat(organization.getMunicipality())
            .isEqualTo("Napoli");

        assertThat(organization.getAddress())
            .isEqualTo("Via Roma 10");

        assertThat(organization.getTaxCode())
            .isEqualTo("DEMO123456789");

        assertThat(organization.getContactPerson())
            .isEqualTo("Mario Rossi");

        assertThat(organization.getType())
            .isEqualTo(OrganizationKind.OPT);
    }

    @Test
    void organizationCannotHaveMissingRequiredData() {
        assertThatThrownBy(() -> new Organization(
            " ",
            "063049",
            "Napoli",
            "Via Roma 10",
            "DEMO123456789",
            "Mario Rossi",
            OrganizationKind.OPT
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void organizationKindIsRequired() {
        assertThatThrownBy(() -> new Organization(
            "Cooperativa Demo",
            "063049",
            "Napoli",
            "Via Roma 10",
            "DEMO123456789",
            "Mario Rossi",
            null
        )).isInstanceOf(NullPointerException.class);
    }
}