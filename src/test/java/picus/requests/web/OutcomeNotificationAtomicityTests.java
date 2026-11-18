package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import picus.catalog.api.CatalogQueryService;
import picus.requests.domain.*;

/** Nessuna transazione esterna al test: la chiamata HTTP deve realmente completare o annullare la propria. */
@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:notification-atomicity")
@AutoConfigureMockMvc
class OutcomeNotificationAtomicityTests {
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired TransactionTemplate transactions;
    @MockitoBean OutcomeNotificationRepository notifications;

    // «Altro da definire» è offerta da tutti e tre gli erogatori demo (vedi DemoProvidersInitializer).
    UUID altro() { return catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id(); }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void notificationFailureRollsBackAcceptanceAndProposalOutcome(boolean directOperator) throws Exception {
        UUID[] ids=transactions.execute(status -> {
            var request=new ServiceRequest(UUID.fromString("11111111-1111-1111-1111-111111111111"),
                altro(),RecipientType.SINGOLO,"Richiesta demo");
            request.takeCharge();
            UUID proposal=request.proposeToProvider(UUID.fromString(directOperator
                ? "77777777-7777-7777-7777-777777777777" : "44444444-4444-4444-4444-444444444444"));
            return new UUID[]{requests.save(request).getId(),proposal};
        });
        when(notifications.save(any())).thenThrow(new IllegalStateException("Errore simulato di persistenza"));
        // Un guasto tecnico non è un conflitto di stato: non diventa 409.
        var call = directOperator
            ? post("/operatore/proposals/" + ids[0] + "/" + ids[1] + "/accept")
                .with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO"))
                .param("appointmentAt", java.time.LocalDate.now(java.time.ZoneId.of("Europe/Rome")).plusDays(7) + "T10:30")
                .param("appointmentLocation", "Sede del servizio")
            : post("/banco/requests/" + ids[0] + "/accept").with(user("operatore-banco").roles("OPERATORE_BANCO"))
                .param("proposalId", ids[1].toString());
        assertThatThrownBy(() -> mvc.perform(call.with(csrf())))
            .hasRootCauseInstanceOf(IllegalStateException.class);
        transactions.executeWithoutResult(status -> {
            var stored=requests.findByIdForBanco(ids[0]).orElseThrow();
            assertThat(stored.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
            assertThat(stored.getPendingProposalId()).isEqualTo(ids[1]);
            assertThat(stored.getProposals().getFirst().getStatus()).isEqualTo(ProposalStatus.PENDING);
            assertThat(stored.getProposals().getFirst().getAppointment()).isNull();
        });
        verify(notifications).save(any());
    }
}
