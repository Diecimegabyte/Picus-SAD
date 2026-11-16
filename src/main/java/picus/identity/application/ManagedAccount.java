package picus.identity.application;

import java.time.Instant;
import java.util.UUID;
import picus.identity.domain.OperatorType;
import picus.identity.domain.Role;

/**
 * Account di una OPT o di un Operatore pagato dal Banco, come lo vede l'Amministratore Account (US-01).
 *
 * <p>I campi dell'OPT sono valorizzati solo per gli Operatori OPT, quelli del profilo solo per gli
 * Operatori pagati dal Banco che ne hanno uno. Le date di creazione, modifica e revoca servono a QS-02.
 *
 * @param id identificativo dell'account
 * @param username username di accesso
 * @param email email di accesso, usata anche come contatto
 * @param role ruolo
 * @param active {@code false} se l'account è revocato
 * @param organizationId OPT dell'account, {@code null} per gli operatori
 * @param organizationName ragione sociale dell'OPT, {@code null} se assente
 * @param municipality comune dell'OPT, {@code null} se assente
 * @param operatorType tipologia dell'operatore, {@code null} se assente
 * @param fullName nome dell'operatore, {@code null} se assente
 * @param phone telefono dell'operatore, {@code null} se assente
 * @param createdBy chi ha creato l'account, {@code null} per gli account demo
 * @param createdAt quando è stato creato, {@code null} per gli account demo
 * @param updatedBy chi l'ha modificato per ultimo, {@code null} se mai modificato
 * @param updatedAt quando è stato modificato per ultimo, {@code null} se mai modificato
 * @param revokedBy chi l'ha revocato, {@code null} se attivo
 * @param revokedAt quando è stato revocato, {@code null} se attivo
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
        Instant revokedAt) {

    /**
     * Dice se l'account è di un Operatore OPT.
     *
     * @return {@code true} per gli Operatori OPT
     */
    public boolean isOpt() {
        return role == Role.OPERATORE_OPT;
    }
}
