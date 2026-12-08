package picus.privacy.application;

import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.audit.api.AuditRetentionService;
import picus.communications.api.CommunicationRetentionService;
import picus.identity.api.IdentityRetentionService;
import picus.reporting.api.ReportingRetentionService;
import picus.requests.api.RequestRetentionService;

@Service
public class DataRetentionJob {

    private static final Logger log = LoggerFactory.getLogger(DataRetentionJob.class);
    private final DataRetentionProperties properties;
    private final Clock clock;
    private final AuditRetentionService auditRetention;
    private final IdentityRetentionService identityRetention;
    private final ReportingRetentionService reportingRetention;
    private final CommunicationRetentionService communicationRetention;
    private final RequestRetentionService requestRetention;

    public DataRetentionJob(
            DataRetentionProperties properties,
            Clock clock,
            AuditRetentionService auditRetention,
            IdentityRetentionService identityRetention,
            ReportingRetentionService reportingRetention,
            CommunicationRetentionService communicationRetention,
            RequestRetentionService requestRetention) {
        this.properties = properties;
        this.clock = clock;
        this.auditRetention = auditRetention;
        this.identityRetention = identityRetention;
        this.reportingRetention = reportingRetention;
        this.communicationRetention = communicationRetention;
        this.requestRetention = requestRetention;
    }

    @Scheduled(cron = "${picus.retention.cron:0 0 3 * * *}")
    @Transactional
    public void scheduledRun() {
        if (properties.isEnabled()) {
            run(Instant.now(clock));
        }
    }

    @Transactional
    public DataRetentionSummary run(Instant now) {
        if (now == null) {
            throw new IllegalArgumentException("La data di esecuzione della retention è obbligatoria");
        }

        Instant sheetCutoff = now.minus(properties.getQuarterlySheets());
        Instant sectionCutoff = now.minus(properties.getSectionOne());
        Instant communicationCutoff = now.minus(properties.getCommunications());
        Instant requestCutoff = now.minus(properties.getRequests());
        Instant accountCutoff = now.minus(properties.getRevokedAccounts());

        ReportingRetentionService.ReportingRetentionSummary reporting =
                reportingRetention.purgeOlderThan(sheetCutoff, sectionCutoff, now);
        int communicationsDeleted = communicationRetention.purgeOlderThan(communicationCutoff);
        int requestsDeleted = requestRetention.purgeResolvedOlderThan(requestCutoff, now);
        var identityResult = identityRetention.anonymizeRevokedAccountsOlderThan(accountCutoff, now);
        reportingRetention.purgeAccountDataOlderThan(identityResult.accountIds(), sheetCutoff, now);
        int accountsAnonymized = identityResult.anonymized();
        long auditDeleted = auditRetention.purgeOlderThan(now.minus(properties.getAuditEvents()));
        log.info("DATA_RETENTION completed sheetsAnonymized={} draftSheetsDeleted={} sectionOneDeleted={} "
                        + "communicationsDeleted={} requestsDeleted={} revokedAccountsAnonymized={} auditDeleted={}",
                reporting.submittedAnonymized(), reporting.draftsDeleted(), reporting.sectionOneDeleted(), communicationsDeleted,
                requestsDeleted, accountsAnonymized, auditDeleted);

        return new DataRetentionSummary(reporting.draftsDeleted(), reporting.submittedAnonymized(), reporting.sectionOneDeleted(),
                communicationsDeleted, requestsDeleted, accountsAnonymized, auditDeleted);
    }

    public record DataRetentionSummary(
            int draftSheetsDeleted,
            int submittedSheetsAnonymized,
            int sectionOneDeleted,
            int communicationsDeleted,
            int requestsDeleted,
            int revokedAccountsAnonymized,
            long auditEventsDeleted) {
    }
}
