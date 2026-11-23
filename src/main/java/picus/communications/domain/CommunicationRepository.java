package picus.communications.domain;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface CommunicationRepository {
    void save(Communication communication);
    Optional<Communication> findById(UUID id);
    List<Communication> findByRecipientGroupIn(Set<RecipientGroupType> recipientGroups);
    List<Communication> findForOrganization(UUID organizationId);

    /**
     * Comunicazioni che un operatore pagato dal Banco deve vedere: quelle a tutti gli operatori e
     * quelle che lo includono tra gli operatori selezionati (gruppi di operatori, US-24).
     *
     * @param operatorAccountId identificativo dell'account operatore
     * @return comunicazioni dalla più recente, lista vuota se nessuna
     */
    List<Communication> findForOperator(UUID operatorAccountId);
}