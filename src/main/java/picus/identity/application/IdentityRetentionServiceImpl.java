package picus.identity.application;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.AccountPrivacyParticipant;
import picus.identity.api.IdentityRetentionService;
import picus.identity.domain.OperatorProfileRepository;
import picus.identity.domain.PasswordResetTokenRepository;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@Service
public class IdentityRetentionServiceImpl implements IdentityRetentionService {

    private final EntityManager entityManager;
    private final UserAccountRepository userAccounts;
    private final OperatorProfileRepository operatorProfiles;
    private final PasswordResetTokenRepository passwordResetTokens;
    private final List<AccountPrivacyParticipant> privacyParticipants;

    public IdentityRetentionServiceImpl(
            EntityManager entityManager,
            UserAccountRepository userAccounts,
            OperatorProfileRepository operatorProfiles,
            PasswordResetTokenRepository passwordResetTokens,
            List<AccountPrivacyParticipant> privacyParticipants) {
        this.entityManager = entityManager;
        this.userAccounts = userAccounts;
        this.operatorProfiles = operatorProfiles;
        this.passwordResetTokens = passwordResetTokens;
        this.privacyParticipants = privacyParticipants;
    }

    @Override
    @Transactional
    public IdentityRetentionResult anonymizeRevokedAccountsOlderThan(Instant cutoff, Instant now) {
        List<UserAccount> accounts = entityManager.createQuery(
                        "select a from UserAccount a "
                                + "where a.active = false and a.revokedAt < :cutoff and a.anonymizedAt is null",
                        UserAccount.class)
                .setParameter("cutoff", cutoff)
                .getResultList();
        List<java.util.UUID> accountIds = new java.util.ArrayList<>(accounts.size());
        for (UserAccount account : accounts) {
            account.anonymize("sistema-retention", now);
            userAccounts.save(account);
            operatorProfiles.deleteById(account.getId());
            passwordResetTokens.deleteByUserAccountId(account.getId());
            for (AccountPrivacyParticipant participant : privacyParticipants) {
                participant.anonymizeAccountDataForRetention(account.getId());
            }
            accountIds.add(account.getId());
        }
        return new IdentityRetentionResult(accounts.size(), List.copyOf(accountIds));
    }
}
