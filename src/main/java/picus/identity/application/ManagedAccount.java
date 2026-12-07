package picus.identity.application;

import java.time.Instant;
import java.util.UUID;
import picus.identity.domain.OperatorType;
import picus.identity.domain.Role;

/**
 * Account di una OPT o di un Operatore pagato dal Banco, come lo vede l'Amministratore Account (US-01, #175).
 *
 * <p>I campi dell'OPT sono valorizzati solo per gli Operatori OPT, quelli del profilo solo per gli
 * Operatori pagati dal Banco che ne hanno uno. Le date di creazione, modifica, revoca e anonimizzazione
 * servono a QS-02 e al GDPR.
 */
public record ManagedAccount(
        UUID id,
        String username,
        String email,
        Role role,
        boolean active,
        UUID organizationId,
        String organizationName,
        String municipality,
        OperatorType operatorType,
        String fullName,
        String phone,
        String createdBy,
        Instant createdAt,
        String updatedBy,
        Instant updatedAt,
        String revokedBy,
        Instant revokedAt,
        String anonymizedBy,
        Instant anonymizedAt) {

    /**
     * Dice se l'account è di un Operatore OPT.
     *
     * @return {@code true} per gli Operatori OPT
     */
    public boolean isOpt() {
        return role == Role.OPERATORE_OPT;
    }

    /**
     * Dice se l'account è già stato anonimizzato ai sensi dell'art. 17 GDPR.
     *
     * @return {@code true} se anonimizzato
     */
    public boolean isAnonymized() {
        return anonymizedAt != null;
    }
}