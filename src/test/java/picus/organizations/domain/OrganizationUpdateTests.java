package picus.organizations.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Modifica dell'anagrafica di una OPT con autore e data (US-01, QS-02). */
class OrganizationUpdateTests {

    private static final Instant NOW = Instant.parse("2026-11-16T10:00:00Z");

    private static Organization opt() {
        return new Organization("OPT Demo", "063049", "Napoli", "Via Roma 10", "DEMO123", "Mario Rossi",
            OrganizationKind.OPT);
    }

    @Test
    void newOrganizationHasAnIdentifierBeforeBeingSaved() {
        assertThat(opt().getId()).isNotNull();
    }

    @Test
    void givenIdentifierIsKept() {
        UUID id = UUID.randomUUID();

        Organization organization = new Organization(id, "OPT Demo", "063049", "Napoli", "Via Roma 10", "DEMO123",
            "Mario Rossi", OrganizationKind.OPT);

        assertThat(organization.getId()).isEqualTo(id);
    }

    @Test
    void updateChangesDataAndRecordsAuthorAndDate() {
        Organization organization = opt();

        organization.update(" OPT Nuova ", "061022", "Caserta", "Via Verdi 1", " nuovo456 ", "Lucia Neri",
            "amministratore-account", NOW);

        assertThat(organization.getName()).isEqualTo("OPT Nuova");
        assertThat(organization.getMunicipalityCode()).isEqualTo("061022");
        assertThat(organization.getMunicipality()).isEqualTo("Caserta");
        assertThat(organization.getAddress()).isEqualTo("Via Verdi 1");
        assertThat(organization.getTaxCode()).isEqualTo("NUOVO456");
        assertThat(organization.getContactPerson()).isEqualTo("Lucia Neri");
        assertThat(organization.getUpdatedBy()).isEqualTo("amministratore-account");
        assertThat(organization.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void invalidUpdateLeavesTheOrganizationUnchanged() {
        Organization organization = opt();

        assertThatThrownBy(() -> organization.update("OPT Nuova", "061022", "Caserta", " ", "NUOVO456", "Lucia Neri",
            "amministratore-account", NOW))
            .isInstanceOf(IllegalArgumentException.class);

        assertThat(organization.getName()).isEqualTo("OPT Demo");
        assertThat(organization.getUpdatedBy()).isNull();
    }
}
