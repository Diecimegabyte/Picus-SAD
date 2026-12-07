package picus.reporting.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import picus.identity.api.IdentityQueryService;
import picus.reporting.application.OperatorQuarterlySheetService;
import picus.reporting.application.SaveOperatorQuarterlySheetCommand;
import picus.reporting.application.SubmitOperatorQuarterlySheetResult;
import picus.reporting.domain.OperatorContractLevel;
import picus.reporting.domain.OperatorContractType;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.ServiceNetworkNode;

/**
 * Invii concorrenti della stessa scheda trimestrale da parte dello stesso operatore (ADR-011):
 * una sola consegna viene confermata e i dati firmati originali restano integri.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:reporting-op-sheet-concurrency")
class OperatorQuarterlySheetConcurrencyTests {

    @Autowired
    private OperatorQuarterlySheetService sheetService;

    @Autowired
    private OperatorQuarterlySheetRepository repository;

    @Autowired
    private IdentityQueryService identity;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void concurrentSubmissionsKeepSingleDeliveryAndOriginalData() throws Exception {
        ReportingQuarter quarter = ReportingQuarter.current().previous();

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("operatore-pagato-dal-banco", null, "ROLE_OPERATORE_PAGATO_DAL_BANCO"));
        UUID operatorId = identity.currentUser().userId();
        sheetService.saveDraftForCurrentOperator(new SaveOperatorQuarterlySheetCommand(
                quarter, contentWithHours("10.00")));
        SecurityContextHolder.clearContext();

        int threads = 4;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<Boolean>> outcomes = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                String hours = Integer.toString(20 + i) + ".00";
                outcomes.add(pool.submit(() -> {
                    SecurityContextHolder.getContext().setAuthentication(
                            new TestingAuthenticationToken(
                                    "operatore-pagato-dal-banco", null, "ROLE_OPERATORE_PAGATO_DAL_BANCO"));
                    try {
                        start.await();
                        SubmitOperatorQuarterlySheetResult result = sheetService.submitForCurrentOperator(
                                new SaveOperatorQuarterlySheetCommand(quarter, contentWithHours(hours)));
                        return result.newlySubmitted();
                    } catch (OptimisticLockingFailureException | IllegalStateException conflict) {
                        return false;
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                }));
            }
            start.countDown();
            pool.shutdown();
            assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        } finally {
            pool.shutdownNow();
        }

        int winners = 0;
        for (Future<Boolean> outcome : outcomes) {
            if (Boolean.TRUE.equals(outcome.get())) {
                winners++;
            }
        }
        assertThat(winners).isEqualTo(1);

        OperatorQuarterlySheet stored =
                repository.findByOperatorAccountIdAndQuarter(operatorId, quarter).orElseThrow();
        assertThat(stored.isSubmitted()).isTrue();
        assertThat(stored.getSubmittedAt()).isNotNull();
        assertThat(stored.getSignedAt()).isNotNull();
        assertThat(stored.getHoursWorked()).isBetween(new BigDecimal("20.00"), new BigDecimal("23.00"));
    }

    private static OperatorSheetContent contentWithHours(String hours) {
        return new OperatorSheetContent(
                "Mario",
                "Rossi",
                "Napoli",
                LocalDate.of(1985, 8, 1),
                "RSSMRA85M01F839K",
                OperatorEmploymentType.INTERNO,
                OperatorContractType.FULL_TIME_INDETERMINATO,
                OperatorContractLevel.D1,
                new BigDecimal("25.00"),
                new BigDecimal(hours),
                5,
                8,
                2,
                Map.of(
                        RecipientCategory.DONNE, 4,
                        RecipientCategory.UOMINI, 4,
                        RecipientCategory.ETA_UNDER_18, 2,
                        RecipientCategory.ETA_18_29, 2,
                        RecipientCategory.ETA_30_64, 3,
                        RecipientCategory.ETA_OVER_65, 1),
                Set.of(ServiceNetworkNode.SERVIZI_SOCIALI_COMUNALI),
                "Raccordo sociale.",
                true,
                "Mario Rossi");
    }
}
