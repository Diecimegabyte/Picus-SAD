package picus.privacy.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.CommunicationRepository;
import picus.communications.domain.RecipientKind;
import picus.communications.domain.RecipientGroupType;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:data-retention-job",
        "picus.retention.quarterly-sheets=730d",
        "picus.retention.section-one=730d",
        "picus.retention.communications=730d",
        "picus.retention.requests=730d",
        "picus.retention.revoked-accounts=730d",
        "picus.retention.audit-events=365d",
        "picus.retention.enabled=true"
})
@Transactional
class DataRetentionJobIntegrationTest {

    @Autowired
    private DataRetentionJob job;

    @Autowired
    private CommunicationRepository communications;

    @Autowired
    private CommunicationRecipientRepository recipients;

    @Autowired
    private UserAccountRepository accounts;

    @Test
    void cancellaSoloLeComunicazioniScaduteEAnonimizzaSoloGliAccountRevocatiScaduti() {
        Instant now = Instant.parse("2026-12-08T12:00:00Z");

        UserAccount oldAccount = new UserAccount(
                "account-v-vecchio",
                "vecchio@example.test",
                "{noop}hash",
                Role.AMMINISTRATORE_ACCOUNT,
                null,
                false);
        oldAccount.recordCreation("sistema", now.minus(1000, ChronoUnit.DAYS));
        oldAccount.revoke("sistema", now.minus(800, ChronoUnit.DAYS));
        accounts.save(oldAccount);

        UserAccount recentAccount = new UserAccount(
                "account-v-recente",
                "recente@example.test",
                "{noop}hash",
                Role.AMMINISTRATORE_ACCOUNT,
                null,
                false);
        recentAccount.recordCreation("sistema", now.minus(100, ChronoUnit.DAYS));
        recentAccount.revoke("sistema", now.minus(100, ChronoUnit.DAYS));
        accounts.save(recentAccount);

        UUID oldCommunicationId = UUID.randomUUID();
        communications.save(new Communication(
                oldCommunicationId,
                "Vecchia comunicazione",
                "Contenuto vecchio",
                RecipientGroupType.ALL_OPERATORS,
                Set.of(),
                CommunicationCategory.INSTITUTIONAL,
                UUID.randomUUID(),
                now.minus(800, ChronoUnit.DAYS)));
        recipients.save(new CommunicationRecipient(
                oldCommunicationId,
                RecipientKind.OPERATORE,
                UUID.randomUUID(),
                "Destinatario Vecchio"));

        UUID recentCommunicationId = UUID.randomUUID();
        communications.save(new Communication(
                recentCommunicationId,
                "Comunicazione recente",
                "Contenuto recente",
                RecipientGroupType.ALL_OPERATORS,
                Set.of(),
                CommunicationCategory.INSTITUTIONAL,
                UUID.randomUUID(),
                now.minus(100, ChronoUnit.DAYS)));

        DataRetentionJob.DataRetentionSummary summary = job.run(now);

        assertThat(summary.communicationsDeleted()).isGreaterThanOrEqualTo(1);
        assertThat(summary.revokedAccountsAnonymized()).isGreaterThanOrEqualTo(1);
        assertThat(communications.findById(oldCommunicationId)).isEmpty();
        assertThat(communications.findById(recentCommunicationId)).isPresent();

        UserAccount anonymized = accounts.findById(oldAccount.getId()).orElseThrow();
        assertThat(anonymized.isAnonymized()).isTrue();
        assertThat(anonymized.getUsername()).startsWith("anonimo-");

        UserAccount stillIdentifiable = accounts.findById(recentAccount.getId()).orElseThrow();
        assertThat(stillIdentifiable.isAnonymized()).isFalse();
        assertThat(stillIdentifiable.getUsername()).isEqualTo("account-v-recente");
    }
}
