package picus.communications.application;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationRepository;
import picus.communications.domain.RecipientGroupType;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CommunicationService {

    private final CommunicationRepository communicationRepository;
    private final Clock clock;

    @Transactional
    public UUID createCommunication(CreateCommunicationCommand command) {
        Communication communication = new Communication(
                UUID.randomUUID(),
                command.title(),
                command.content(),
                command.recipientGroup(),
                command.targetOrganizationIds(),
                command.category(),
                command.authorAccountId(),
                Instant.now(clock)
        );
        communicationRepository.save(communication);
        return communication.getId();
    }

    @Transactional(readOnly = true)
    public List<CommunicationSummaryView> listForOrganization(UUID organizationId) {
        return communicationRepository.findForOrganization(organizationId)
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
                c.getCategory(),
                c.getCreatedAt()
        );
    }
}