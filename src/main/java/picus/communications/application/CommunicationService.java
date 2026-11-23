package picus.communications.application;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.api.RecipientGroupSummaryView;
import picus.communications.api.ResolvedRecipientView;
import picus.communications.domain.AudienceType;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationRepository;
import picus.communications.domain.RecipientGroupType;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Invio e consultazione delle comunicazioni istituzionali (US-12, US-24 AC 3).
 */
@Service
@RequiredArgsConstructor
public class CommunicationService {

    private final CommunicationRepository communicationRepository;
    private final RecipientResolver recipientResolver;
    private final RecipientGroupService recipientGroupService;
    private final Clock clock;

    /**
     * Invia una comunicazione: risolve i destinatari, toglie gli esclusi e salva nella stessa transazione.
     *
     * @param command dati dell'invio
     * @return identificativo della comunicazione
     * @throws IllegalArgumentException se manca il gruppo o non resta nessun destinatario
     */
    @Transactional
    public UUID createCommunication(CreateCommunicationCommand command) {
        RecipientResolver.ResolvedAudience audience =
                recipientResolver.resolve(command.audience(), command.groupId(), command.excludedIds());

        Communication communication = new Communication(
                UUID.randomUUID(),
                command.title(),
                command.content(),
                audience.storedType(),
                audience.organizationIds(),
                audience.operatorIds(),
                audience.label(),
                command.category(),
                command.authorAccountId(),
                Instant.now(clock)
        );
        communicationRepository.save(communication);
        return communication.getId();
    }

    /**
     * Per ogni scelta possibile nel form di invio, i destinatari che il Banco può escludere.
     *
     * <p>Le chiavi sono {@code TUTTE_LE_OPT}, {@code TUTTI_GLI_OPERATORI} e l'identificativo di ogni gruppo.
     *
     * @return destinatari per scelta, nell'ordine del form
     */
    @Transactional(readOnly = true)
    public Map<String, List<ResolvedRecipientView>> recipientsByChoice() {
        Map<String, List<ResolvedRecipientView>> result = new LinkedHashMap<>();
        result.put(AudienceType.TUTTE_LE_OPT.name(), recipientResolver.candidates(AudienceType.TUTTE_LE_OPT, null));
        result.put(AudienceType.TUTTI_GLI_OPERATORI.name(), recipientResolver.candidates(AudienceType.TUTTI_GLI_OPERATORI, null));
        for (RecipientGroupSummaryView group : recipientGroupService.listAllGroups()) {
            result.put(group.id().toString(), recipientResolver.candidates(AudienceType.GRUPPO, group.id()));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<CommunicationSummaryView> listForOrganization(UUID organizationId) {
        return communicationRepository.findForOrganization(organizationId)
                .stream()
                .map(this::toSummaryView)
                .toList();
    }

    /**
     * Comunicazioni per un operatore pagato dal Banco: a tutti gli operatori o a un gruppo che lo comprende.
     *
     * @param operatorAccountId account dell'operatore
     * @return comunicazioni dalla più recente
     */
    @Transactional(readOnly = true)
    public List<CommunicationSummaryView> listForOperator(UUID operatorAccountId) {
        return communicationRepository.findForOperator(operatorAccountId)
                .stream()
                .map(this::toSummaryView)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CommunicationSummaryView> listForRecipientGroup(RecipientGroupType recipientGroup) {
        return communicationRepository.findByRecipientGroupIn(Set.of(recipientGroup))
                .stream()
                .map(this::toSummaryView)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CommunicationSummaryView> listAllForBanco() {
        return communicationRepository.findByRecipientGroupIn(Set.of(RecipientGroupType.values()))
                .stream()
                .map(this::toSummaryView)
                .toList();
    }

    private CommunicationSummaryView toSummaryView(Communication c) {
        return new CommunicationSummaryView(
                c.getId(),
                c.getTitle(),
                c.getContent(),
                c.getRecipientGroup(),
                c.getTargetOrganizationIds(),
                c.getAudienceLabel(),
                c.getCategory(),
                c.getCreatedAt()
        );
    }
}
