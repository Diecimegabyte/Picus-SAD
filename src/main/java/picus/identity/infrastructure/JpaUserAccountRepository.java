package picus.identity.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/** Implementazione JPA del repository degli account, generata da Spring Data. */
public interface JpaUserAccountRepository extends JpaRepository<UserAccount, UUID>, UserAccountRepository {

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserAccount u where u.id = :id")
    Optional<UserAccount> findLockedById(@Param("id") UUID id);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserAccount u where lower(u.username) = lower(:value) or lower(u.email) = lower(:value)")
    Optional<UserAccount> findLockedByUsernameOrEmail(@Param("value") String value);

    /**
     * Cerca per username o per email, senza distinguere maiuscole e minuscole.
     *
     * @param value username o email inseriti al login
     * @return l'account, o {@code Optional} vuoto se non esiste
     */
    @Override
    @Query("select u from UserAccount u where lower(u.username) = lower(:value) or lower(u.email) = lower(:value)")
    Optional<UserAccount> findByUsernameOrEmail(@Param("value") String value);

    @Override
    @Query("select u.email from UserAccount u where u.active = true and u.role = :role and u.organizationId in :ids")
    List<String> findActiveEmailsByOrganizationIds(@Param("role") Role role, @Param("ids") Collection<UUID> ids);

    @Override
    @Query("select u.email from UserAccount u where u.active = true and u.role = :role and u.id in :ids")
    List<String> findActiveEmailsByAccountIds(@Param("role") Role role, @Param("ids") Collection<UUID> ids);
}
