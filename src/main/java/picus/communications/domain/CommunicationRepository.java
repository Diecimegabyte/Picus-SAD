package picus.communications.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Comunicazioni inviate dal Banco. Chi le vede non si decide qui: lo dicono le righe di
 * {@link CommunicationRecipientRepository} (ADR-010 §1).
 */
public interface CommunicationRepository {
    void save(Communication communication);
    Optional<Communication> findById(UUID id);
    List<Communication> findByRecipientGroupIn(Set<RecipientGroupType> recipientGroups);

    /**
     * Comunicazioni con gli identificativi dati, dalla più recente.
     *
     * @param ids identificativi, presi dalle righe destinatario
     * @return comunicazioni trovate, lista vuota se nessuna
     */
    List<Communication> findAllByIds(Collection<UUID> ids);
}
