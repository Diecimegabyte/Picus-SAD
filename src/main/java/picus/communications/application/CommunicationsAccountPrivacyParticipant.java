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
 * associate all'account e, in anonimizzazione, sostituisce il nominativo con "Account anonimizzato"
 * preservando le prove temporali ex art. 17.3.b GDPR e ADR-007.
 */
@Component
@RequiredArgsConstructor
public class CommunicationsAccountPrivacyParticipant implements AccountPrivacyParticipant {

    private final CommunicationRecipientRepository recipients;

    @Override
    @Transactional(readOnly = true)
    public AccountDataSection exportAccountData(UUID accountId, UUID organizationId) {
        List<CommunicationRecipient> receipts = findAccountReceipts(accountId);
        List<Entry> entries = new ArrayList<>(receipts.size());
        for (CommunicationRecipient receipt : receipts) {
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
        return new AccountDataSection("communications_receipts", List.copyOf(entries));
    }

    @Override
    @Transactional
    public void anonymizeAccountData(UUID accountId) {
        for (CommunicationRecipient receipt : findAccountReceipts(accountId)) {
            receipt.anonymizeDisplayName();
            recipients.save(receipt);
        }
    }

    private List<CommunicationRecipient> findAccountReceipts(UUID accountId) {
        List<CommunicationRecipient> result = new ArrayList<>();
        for (RecipientKind kind : RecipientKind.values()) {
            if (!"OPT".equals(kind.name())) {
                result.addAll(recipients.findByRecipientKindAndRecipientId(kind, accountId));
            }
        }
        return result;
    }
}