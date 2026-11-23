package picus.communications.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import picus.communications.api.RecipientGroupQueryService;
import picus.communications.api.ResolvedRecipientView;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.CommunicationRepository;
import picus.communications.domain.RecipientGroupType;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class CommunicationServiceTests {

    private CommunicationRepository repository;
    private RecipientGroupQueryService recipientGroupQueryService;
    private Clock clock;
    private CommunicationService service;

    @BeforeEach
    void setUp() {
        repository = mock(CommunicationRepository.class);
        recipientGroupQueryService = mock(RecipientGroupQueryService.class);
        clock = Clock.fixed(Instant.parse("2026-11-21T10:00:00Z"), ZoneId.of("UTC"));
        service = new CommunicationService(repository, recipientGroupQueryService, clock);
    }

    @Test
    void createsAndSavesQuarterlyReportReminder() {
        UUID authorId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        UUID targetOrgId = UUID.randomUUID();

        // ResolvedRecipientView usa l'enum dell'API (picus.communications.api.RecipientGroupType.OPT)
        when(recipientGroupQueryService.resolveRecipients(eq(groupId), any()))
                .thenReturn(List.of(new ResolvedRecipientView(
                        targetOrgId,
                        "OPT Alpha",
                        picus.communications.api.RecipientGroupType.OPT,
                        "Napoli"
                )));

        // CreateCommunicationCommand usa l'enum di dominio (RecipientGroupType.SPECIFIC_OPTS)
        CreateCommunicationCommand command = new CreateCommunicationCommand(
                "Sollecito Scheda Trimestrale Q4",
                "Si ricorda di inviare la scheda entro il 30 del mese.",
                RecipientGroupType.SPECIFIC_OPTS,
                groupId,
                Set.of(),
                CommunicationCategory.QUARTERLY_REPORT_REMINDER,
                authorId
        );

        UUID generatedId = service.createCommunication(command);

        assertThat(generatedId).isNotNull();
        ArgumentCaptor<Communication> captor = ArgumentCaptor.forClass(Communication.class);
        verify(repository).save(captor.capture());

        Communication saved = captor.getValue();
        assertThat(saved.getTitle()).isEqualTo("Sollecito Scheda Trimestrale Q4");
        assertThat(saved.getCategory()).isEqualTo(CommunicationCategory.QUARTERLY_REPORT_REMINDER);
        assertThat(saved.getTargetOrganizationIds()).containsExactly(targetOrgId);
        assertThat(saved.getCreatedAt()).isEqualTo(Instant.parse("2026-11-21T10:00:00Z"));
    }

    @Test
    void listsCommunicationsForSpecificOrganization() {
        UUID orgId = UUID.randomUUID();
        Communication c1 = new Communication(
                UUID.randomUUID(), "Titolo 1", "Testo 1",
                RecipientGroupType.SPECIFIC_OPTS, Set.of(orgId),
                CommunicationCategory.QUARTERLY_REPORT_REMINDER, UUID.randomUUID(), Instant.now(clock)
        );
        when(repository.findForOrganization(orgId)).thenReturn(List.of(c1));

        List<CommunicationSummaryView> result = service.listForOrganization(orgId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).title()).isEqualTo("Titolo 1");
        assertThat(result.get(0).category()).isEqualTo(CommunicationCategory.QUARTERLY_REPORT_REMINDER);
    }
}