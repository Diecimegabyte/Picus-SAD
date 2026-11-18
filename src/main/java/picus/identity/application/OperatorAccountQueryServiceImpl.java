package picus.identity.application;

import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.OperatorAccountQueryService;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class OperatorAccountQueryServiceImpl implements OperatorAccountQueryService {
    private final UserAccountRepository accounts;

    @Override
    public Optional<UUID> findActiveAccountId(String username) {
        return accounts.findByUsernameOrEmail(username)
            .filter(UserAccount::isActive)
            .filter(account -> account.getRole() == Role.OPERATORE_PAGATO_DAL_BANCO)
            .map(UserAccount::getId);
    }
}
