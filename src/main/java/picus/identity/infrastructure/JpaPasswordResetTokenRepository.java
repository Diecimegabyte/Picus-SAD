package picus.identity.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import picus.identity.domain.PasswordResetToken;
import picus.identity.domain.PasswordResetTokenRepository;

/** Implementazione JPA del repository dei token di reset, generata da Spring Data. */
public interface JpaPasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, UUID>, PasswordResetTokenRepository {
}
