package picus.communications.application;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.RecipientKind;
import picus.identity.api.AccountDataSection;
import picus.identity.api.AccountDataSection.Entry;
import picus.identity.api.AccountDataSection.Field;
import picus.identity.api.AccountPrivacyParticipant;

/**
 * Partecipante privacy per il modulo {@code communications} (#175): esporta le ricevute di lettura
 * dirette dell'account nonché le evidenze individuali di apertura/conferma registrate sulle
 * comunicazioni indirizzate alla propria OPT ({@code openedByAccountId} / {@code confirmedByAccountId}),
 * senza esporre le attività degli altri operatori della stessa organizzazione.
 */
@Component
@RequiredArgsConstructor
public class CommunicationsAccountPrivacyParticipant implements AccountPrivacyParticipant {

    private final CommunicationRecipientRepository recipients;

    @Override
    @Transactional(readOnly = true)
    public AccountDataSection exportAccountData(UUID accountId, UUID organizationId) {
        List<Entry> entries = new ArrayList<>();
        for (CommunicationRecipient receipt : findDirectAccountReceipts(accountId)) {
            List<Field> fields = new ArrayList<>();
            fields.add(new Field("communicationId", receipt.getCommunicationId().toString()));
            fields.add(new Field("recipientKind", receipt.getRecipientKind().name()));
            fields.add(new Field("displayName", receipt.getDisplayName()));
            if (receipt.getOpenedAt() != null) {
                fields.add(new Field("openedAt", receipt.getOpenedAt().toString()));
            }
            if (receipt.getConfirmedAt() != null) {
                fields.add(new Field("confirmedAt", receipt.getConfirmedAt().toString()));
            }
            entries.add(new Entry(List.copyOf(fields)));
        }
        if (organizationId != null) {
            for (CommunicationRecipient receipt :
                    recipients.findByRecipientKindAndRecipientId(RecipientKind.OPT, organizationId)) {
                boolean openedByAccount = accountId.equals(receipt.getOpenedByAccountId());
                boolean confirmedByAccount = accountId.equals(receipt.getConfirmedByAccountId());
                if (!openedByAccount && !confirmedByAccount) {
                    continue;
                }
                List<Field> fields = new ArrayList<>();
                fields.add(new Field("communicationId", receipt.getCommunicationId().toString()));
                fields.add(new Field("recipientKind", receipt.getRecipientKind().name()));
                fields.add(new Field("organizationId", receipt.getRecipientId().toString()));
                if (openedByAccount && receipt.getOpenedAt() != null) {
                    fields.add(new Field("openedAt", receipt.getOpenedAt().toString()));
                }
                if (confirmedByAccount && receipt.getConfirmedAt() != null) {
                    fields.add(new Field("confirmedAt", receipt.getConfirmedAt().toString()));
                }
                entries.add(new Entry(List.copyOf(fields)));
            }
        }
        return new AccountDataSection("communications_receipts", List.copyOf(entries));
    }

    @Override
    @Transactional
    public void anonymizeAccountData(UUID accountId) {
        for (CommunicationRecipient receipt : findDirectAccountReceipts(accountId)) {
            receipt.anonymizeAccount(accountId);
            recipients.save(receipt);
        }
        for (CommunicationRecipient receipt :
                recipients.findByOpenedByAccountIdOrConfirmedByAccountId(accountId, accountId)) {
            receipt.anonymizeAccount(accountId);
            recipients.save(receipt);
        }
    }

    private List<CommunicationRecipient> findDirectAccountReceipts(UUID accountId) {
        List<CommunicationRecipient> result = new ArrayList<>();
        for (RecipientKind kind : RecipientKind.values()) {
            if (kind != RecipientKind.OPT) {
                result.addAll(recipients.findByRecipientKindAndRecipientId(kind, accountId));
            }
        }
        return result;
    }
}