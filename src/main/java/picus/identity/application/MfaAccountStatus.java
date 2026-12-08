package picus.identity.application;

import java.util.UUID;
import picus.identity.domain.Role;

public record MfaAccountStatus(
        UUID id,
        String username,
        Role role,
        boolean enabled,
        boolean active,
        boolean required,
        boolean reactivationRequired) {
}
