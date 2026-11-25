package picus.communications.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import picus.communications.domain.AudienceType;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.RecipientKind;

/**
 * Due conferme concorrenti dello stesso destinatario (US-14, ADR-010 §1): l'aggiornamento condizionale atomico
 * conserva una sola conferma, e chi arriva secondo riceve la ricevuta già registrata invece di sovrascriverla.
 *
 * <p>Senza {@code @Transactional}: ogni conferma gira nella sua transazione, come due POST veri.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:comm-concurrent-confirm")
class ConcurrentReadConfirmationTests {

    private static final UUID OPT_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired CommunicationService communications;
    @Autowired CommunicationInboxService inbox;
    @Autowired CommunicationRecipientRepository recipients;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void twoConcurrentConfirmationsKeepTheFirstOne() throws Exception {
        UUID id = communications.createCommunication(new CreateCommunicationCommand(
            "Conferme concorrenti", "Testo.", AudienceType.TUTTE_LE_OPT, null, Set.of(),
            CommunicationCategory.INSTITUTIONAL, UUID.randomUUID()));

        int threads = 4;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<Optional<Instant>>> results = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    SecurityContextHolder.getContext().setAuthentication(
                        new TestingAuthenticationToken("operatore-opt", null, "ROLE_OPERATORE_OPT"));
                    try {
                        start.await();
                        return inbox.confirm(id);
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

        CommunicationRecipient row = recipients
            .findByCommunicationIdAndRecipientKindAndRecipientId(id, RecipientKind.OPT, OPT_ALPHA).orElseThrow();
        assertThat(row.getConfirmedAt()).isNotNull();
        for (Future<Optional<Instant>> result : results) {
            // Ogni richiesta riceve la stessa ricevuta: quella della prima conferma registrata.
            assertThat(result.get()).contains(row.getConfirmedAt());
        }
    }
}
