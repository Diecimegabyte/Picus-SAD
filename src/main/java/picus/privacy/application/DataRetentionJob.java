package picus.privacy.application;

import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.audit.api.AuditRetentionService;
import picus.identity.api.AccountPrivacyParticipant;
import picus.identity.domain.OperatorProfileRepository;
import picus.identity.domain.PasswordResetTokenRepository;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SubmissionStatus;
import picus.requests.domain.ServiceRequest;

@Service
public class DataRetentionJob {

    private static final Logger log = LoggerFactory.getLogger(DataRetentionJob.class);
    private final EntityManager entityManager;
    private final DataRetentionProperties properties;
    private final Clock clock;
    private final AuditRetentionService auditRetention;
    private final UserAccountRepository userAccounts;
    private final OperatorProfileRepository operatorProfiles;
    private final PasswordResetTokenRepository passwordResetTokens;
    private final List<AccountPrivacyParticipant> accountPrivacyParticipants;

    public DataRetentionJob(
            EntityManager entityManager,
            DataRetentionProperties properties,
            Clock clock,
            AuditRetentionService auditRetention,
            UserAccountRepository userAccounts,
            OperatorProfileRepository operatorProfiles,
            PasswordResetTokenRepository passwordResetTokens,
            List<AccountPrivacyParticipant> accountPrivacyParticipants) {
        this.entityManager = entityManager;
        this.properties = properties;
        this.clock = clock;
        this.auditRetention = auditRetention;
        this.userAccounts = userAccounts;
        this.operatorProfiles = operatorProfiles;
        this.passwordResetTokens = passwordResetTokens;
        this.accountPrivacyParticipants = accountPrivacyParticipants;
    }

    @Scheduled(cron = "${picus.retention.cron:0 0 3 * * *}")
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
        int draftsDeleted = deleteDraftSheets(sheetCutoff);
        int submittedAnonymized = anonymizeSubmittedSheets(sheetCutoff, now);

        Instant sectionCutoff = now.minus(properties.getSectionOne());
        int sectionDeleted = deleteSectionOneReports(sectionCutoff);

        Instant communicationCutoff = now.minus(properties.getCommunications());
        int communicationsDeleted = deleteCommunications(communicationCutoff);

        Instant requestCutoff = now.minus(properties.getRequests());
        int requestsDeleted = deleteResolvedRequests(requestCutoff);

        Instant accountCutoff = now.minus(properties.getRevokedAccounts());
        int accountsAnonymized = anonymizeRevokedAccounts(accountCutoff, now);

        long auditDeleted = auditRetention.purgeOlderThan(now.minus(properties.getAuditEvents()));
        log.info("DATA_RETENTION completed sheetsAnonymized={} draftSheetsDeleted={} sectionOneDeleted={} "
                        + "communicationsDeleted={} requestsDeleted={} revokedAccountsAnonymized={} auditDeleted={}",
                submittedAnonymized, draftsDeleted, sectionDeleted, communicationsDeleted,
                requestsDeleted, accountsAnonymized, auditDeleted);

        return new DataRetentionSummary(draftsDeleted, submittedAnonymized, sectionDeleted,
                communicationsDeleted, requestsDeleted, accountsAnonymized, auditDeleted);
    }

    private int deleteDraftSheets(Instant cutoff) {
        List<OperatorQuarterlySheet> sheets = entityManager.createQuery(
                        "select s from OperatorQuarterlySheet s where s.status = :draft and s.updatedAt < :cutoff",
                        OperatorQuarterlySheet.class)
                .setParameter("draft", SubmissionStatus.DRAFT)
                .setParameter("cutoff", cutoff)
                .getResultList();
        sheets.forEach(entityManager::remove);
        return sheets.size();
    }

    private int anonymizeSubmittedSheets(Instant cutoff, Instant now) {
        List<OperatorQuarterlySheet> sheets = entityManager.createQuery(
                        "select s from OperatorQuarterlySheet s "
                                + "where s.status = :submitted and s.submittedAt < :cutoff and s.anonymized = false",
                        OperatorQuarterlySheet.class)
                .setParameter("submitted", SubmissionStatus.SUBMITTED)
                .setParameter("cutoff", cutoff)
                .getResultList();
        for (OperatorQuarterlySheet sheet : sheets) {
            sheet.anonymizePersonalData(sheet.getOperatorAccountId(), now);
        }
        return sheets.size();
    }

    private int deleteSectionOneReports(Instant cutoff) {
        List<SectionOneReport> reports = entityManager.createQuery(
                        "select r from SectionOneReport r "
                                + "where (r.status = :submitted and r.submittedAt < :cutoff) "
                                + "or (r.status = :draft and r.updatedAt < :cutoff)",
                        SectionOneReport.class)
                .setParameter("submitted", SubmissionStatus.SUBMITTED)
                .setParameter("draft", SubmissionStatus.DRAFT)
                .setParameter("cutoff", cutoff)
                .getResultList();
        reports.forEach(entityManager::remove);
        return reports.size();
    }

    private int deleteCommunications(Instant cutoff) {
        List<?> rows = entityManager.createNativeQuery(
                        "select id from communications where created_at < :cutoff")
                .setParameter("cutoff", cutoff)
                .getResultList();
        List<UUID> ids = rows.stream()
                .map(DataRetentionJob::toUuid)
                .toList();
        if (ids.isEmpty()) {
            return 0;
        }
        entityManager.createNativeQuery(
                        "delete from communication_recipients where communication_id in (:ids)")
                .setParameter("ids", ids)
                .executeUpdate();
        entityManager.createNativeQuery(
                        "delete from communication_attachments where communication_id in (:ids)")
                .setParameter("ids", ids)
                .executeUpdate();
        entityManager.createNativeQuery(
                        "delete from communication_target_organizations where communication_id in (:ids)")
                .setParameter("ids", ids)
                .executeUpdate();
        entityManager.createNativeQuery(
                        "delete from communication_target_operators where communication_id in (:ids)")
                .setParameter("ids", ids)
                .executeUpdate();
        entityManager.createNativeQuery(
                        "delete from communications where id in (:ids)")
                .setParameter("ids", ids)
                .executeUpdate();
        return ids.size();
    }

    private static UUID toUuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof byte[] bytes && bytes.length == 16) {
            long most = 0;
            long least = 0;
            for (int i = 0; i < 8; i++) {
                most = (most << 8) | (bytes[i] & 0xffL);
                least = (least << 8) | (bytes[i + 8] & 0xffL);
            }
            return new UUID(most, least);
        }
        return UUID.fromString(value.toString());
    }

    private int deleteResolvedRequests(Instant cutoff) {
        List<ServiceRequest> requests = entityManager.createQuery(
                        "select r from ServiceRequest r where r.resolvedAt < :cutoff",
                        ServiceRequest.class)
                .setParameter("cutoff", cutoff)
                .getResultList();
        requests.forEach(entityManager::remove);
        return requests.size();
    }

    private int anonymizeRevokedAccounts(Instant cutoff, Instant now) {
        List<UserAccount> accounts = entityManager.createQuery(
                        "select a from UserAccount a "
                                + "where a.active = false and a.revokedAt < :cutoff and a.anonymizedAt is null",
                        UserAccount.class)
                .setParameter("cutoff", cutoff)
                .getResultList();
        for (UserAccount account : accounts) {
            account.anonymize("sistema-retention", now);
            userAccounts.save(account);
            operatorProfiles.deleteById(account.getId());
            passwordResetTokens.deleteByUserAccountId(account.getId());
            for (AccountPrivacyParticipant participant : accountPrivacyParticipants) {
                participant.anonymizeAccountData(account.getId());
            }
        }
        return accounts.size();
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
