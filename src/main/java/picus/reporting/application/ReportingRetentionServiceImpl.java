package picus.reporting.application;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Collection;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.reporting.api.ReportingRetentionService;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SubmissionStatus;

@Service
public class ReportingRetentionServiceImpl implements ReportingRetentionService {

    private final EntityManager entityManager;

    public ReportingRetentionServiceImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public ReportingRetentionSummary purgeOlderThan(Instant sheetsCutoff, Instant sectionCutoff, Instant now) {
        List<OperatorQuarterlySheet> drafts = entityManager.createQuery(
                        "select s from OperatorQuarterlySheet s where s.status = :draft and s.updatedAt < :cutoff",
                        OperatorQuarterlySheet.class)
                .setParameter("draft", SubmissionStatus.DRAFT)
                .setParameter("cutoff", sheetsCutoff)
                .getResultList();
        drafts.forEach(entityManager::remove);

        List<OperatorQuarterlySheet> submitted = entityManager.createQuery(
                        "select s from OperatorQuarterlySheet s "
                                + "where s.status = :submitted and s.ministerSubmittedAt < :cutoff "
                                + "and s.ministerSubmittedAt is not null and s.anonymized = false",
                        OperatorQuarterlySheet.class)
                .setParameter("submitted", SubmissionStatus.SUBMITTED)
                .setParameter("cutoff", sheetsCutoff)
                .getResultList();
        submitted.forEach(sheet -> sheet.anonymizePersonalData(sheet.getOperatorAccountId(), now));

        List<SectionOneReport> reports = entityManager.createQuery(
                        "select r from SectionOneReport r "
                                + "where (r.status = :submitted and r.submittedAt < :cutoff) "
                                + "or (r.status = :draft and r.updatedAt < :cutoff)",
                        SectionOneReport.class)
                .setParameter("submitted", SubmissionStatus.SUBMITTED)
                .setParameter("draft", SubmissionStatus.DRAFT)
                .setParameter("cutoff", sectionCutoff)
                .getResultList();
        reports.forEach(entityManager::remove);

        return new ReportingRetentionSummary(drafts.size(), submitted.size(), reports.size());
    }

    @Override
    @Transactional
    public ReportingRetentionSummary purgeAccountDataOlderThan(
            Collection<UUID> accountIds, Instant sheetsCutoff, Instant now) {
        if (accountIds == null || accountIds.isEmpty()) {
            return new ReportingRetentionSummary(0, 0, 0);
        }
        List<OperatorQuarterlySheet> sheets = entityManager.createQuery(
                        "select s from OperatorQuarterlySheet s "
                                + "where s.operatorAccountId in :accountIds",
                        OperatorQuarterlySheet.class)
                .setParameter("accountIds", accountIds)
                .getResultList();
        int draftsDeleted = 0;
        int submittedAnonymized = 0;
        for (OperatorQuarterlySheet sheet : sheets) {
            if (!sheet.isSubmitted() && sheet.getUpdatedAt().isBefore(sheetsCutoff)) {
                entityManager.remove(sheet);
                draftsDeleted++;
            } else if (sheet.isSubmitted()
                    && sheet.getMinisterSubmittedAt() != null
                    && sheet.getMinisterSubmittedAt().isBefore(sheetsCutoff)
                    && !sheet.isAnonymized()) {
                sheet.anonymizePersonalData(sheet.getOperatorAccountId(), now);
                submittedAnonymized++;
            }
        }
        return new ReportingRetentionSummary(draftsDeleted, submittedAnonymized, 0);
    }
}
