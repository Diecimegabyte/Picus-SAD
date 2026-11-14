package picus.identity.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;

/** Implementazione JPA del repository degli account, generata da Spring Data. */
public interface JpaUserAccountRepository extends JpaRepository<UserAccount, UUID>, UserAccountRepository {

    /**
     * Cerca per username o per email, senza distinguere maiuscole e minuscole.
     *
     * @param value username o email inseriti al login
     * @return l'account, o {@code Optional} vuoto se non esiste
     */
    @Override
    @Query("select u from UserAccount u where lower(u.username) = lower(:value) or lower(u.email) = lower(:value)")
    Optional<UserAccount> findByUsernameOrEmail(@Param("value") String value);
}
