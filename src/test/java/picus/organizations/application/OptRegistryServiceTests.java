package picus.organizations.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import picus.audit.api.AuditEventRecorder;
import picus.audit.api.AuditEventType;
import picus.audit.api.AuditTargetType;
import picus.organizations.api.Municipality;
import picus.organizations.api.MunicipalityDirectory;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationKind;
import picus.organizations.domain.OrganizationRepository;

@ExtendWith(MockitoExtension.class)
class OptRegistryServiceTests {

    @Mock
    OrganizationRepository organizations;

    @Mock
    MunicipalityDirectory municipalities;

    @Mock
    AuditEventRecorder auditEvents;

    OptRegistryService service;

    @BeforeEach
    void setup() {
        service = new OptRegistryService(organizations, municipalities, auditEvents);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("amministratore-account", "x",
                        List.of(new SimpleGrantedAuthority("ROLE_AMMINISTRATORE_ACCOUNT"))));
    }

    @AfterEach
    void cleanupSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registerOptSavesOrganizationAndRecordsAuditEvent() {
        when(municipalities.find("063049"))
                .thenReturn(Optional.of(new Municipality("063049", "Napoli", "063", "NA")));
        when(organizations.save(any(Organization.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UUID id = service.registerOpt("Associazione Sole", "063049", "Via Roma 1", "CF123456789", "Anna Bianchi");

        assertThat(id).isNotNull();
        verify(auditEvents).record(
                AuditEventType.OPT_REGISTRATA,
                "amministratore-account",
                AuditTargetType.OPT,
                id.toString(),
                "Associazione Sole");
    }

    @Test
    void updateOptSavesChangesAndRecordsAuditEvent() {
        UUID id = UUID.randomUUID();
        Organization existing = new Organization(
                id, "Associazione Sole", "063049", "Napoli", "Via Roma 1", "CF123456789", "Anna Bianchi",
                OrganizationKind.OPT);
        when(organizations.findByIdForUpdate(id)).thenReturn(Optional.of(existing));
        when(municipalities.find("063060"))
                .thenReturn(Optional.of(new Municipality("063060", "Pozzuoli", "063", "NA")));
        when(organizations.save(any(Organization.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.update(id, "Associazione Sole ETS", "063060", "Via Solfatara 2", "CF123456789", "Luca Verdi", "Parrocchia");

        assertThat(existing.getName()).isEqualTo("Associazione Sole ETS");
        assertThat(existing.getMunicipality()).isEqualTo("Pozzuoli");
        assertThat(existing.getCategory()).isEqualTo("Parrocchia");
        verify(auditEvents).record(
                AuditEventType.OPT_MODIFICATA,
                "amministratore-account",
                AuditTargetType.OPT,
                id.toString(),
                "Associazione Sole ETS");
    }

    @Test
    void updateOptUpdatesWhenMunicipalityNameChangesWithSameCode() {
        UUID id = UUID.randomUUID();
        Organization existing = new Organization(
                id, "Associazione Sole", "063049", "Napoli Centro", "Via Roma 1", "CF123456789", "Anna Bianchi",
                OrganizationKind.OPT, "Parrocchia");
        when(organizations.findByIdForUpdate(id)).thenReturn(Optional.of(existing));
        when(municipalities.find("063049"))
                .thenReturn(Optional.of(new Municipality("063049", "Napoli", "063", "NA")));
        when(organizations.save(any(Organization.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.update(id, "Associazione Sole", "063049", "Via Roma 1", "CF123456789", "Anna Bianchi", "Parrocchia");

        assertThat(existing.getMunicipality()).isEqualTo("Napoli");
        verify(auditEvents).record(
                AuditEventType.OPT_MODIFICATA,
                "amministratore-account",
                AuditTargetType.OPT,
                id.toString(),
                "Associazione Sole");
    }

    @Test
    void updateOptWithoutChangesDoesNotSaveOrRecordAuditEvent() {
        UUID id = UUID.randomUUID();
        Organization existing = new Organization(
                id, "Associazione Sole", "063049", "Napoli", "Via Roma 1", "CF123456789", "Anna Bianchi",
                OrganizationKind.OPT, "Parrocchia");
        when(organizations.findByIdForUpdate(id)).thenReturn(Optional.of(existing));
        when(municipalities.find("063049"))
                .thenReturn(Optional.of(new Municipality("063049", "Napoli", "063", "NA")));

        service.update(id, "Associazione Sole", "063049", "Via Roma 1", "cf123456789", "Anna Bianchi", "Parrocchia");

        verify(organizations, never()).save(any());
        verifyNoInteractions(auditEvents);
    }

    @Test
    void invalidMunicipalityRejectsBeforeSavingOrAuditing() {
        when(municipalities.find("999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registerOpt("OPT Test", "999999", "Via X", "CF000", "Referente"))
                .isInstanceOf(IllegalArgumentException.class);

        verify(organizations, never()).save(any());
        verifyNoInteractions(auditEvents);
    }
}