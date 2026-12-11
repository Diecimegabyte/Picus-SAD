package picus.identity.application;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import picus.identity.api.AccountDataSection;
import picus.identity.api.AccountDataSection.Entry;
import picus.identity.api.AccountDataSection.Field;
import picus.identity.api.AccountPrivacyParticipant;
import picus.organizations.api.OptProposalPrivacyEntry;
import picus.organizations.api.OptProposalPrivacyService;

/**
 * Collega le proposte di modifica anagrafica OPT (US-34) al flusso centralizzato di export
 * e anonimizzazione GDPR gestito da {@link AccountPrivacyService} (#175).
 */
@Component
@RequiredArgsConstructor
class OptChangeProposalPrivacyParticipant implements AccountPrivacyParticipant {

    private final OptProposalPrivacyService proposalPrivacy;

    @Override
    public AccountDataSection exportAccountData(UUID accountId, UUID organizationId) {
        List<Entry> entries = proposalPrivacy.findProposalsByRequesterAccount(accountId).stream()
                .map(OptChangeProposalPrivacyParticipant::toSectionEntry)
                .toList();
        return new AccountDataSection("organization_change_proposals", entries);
    }

    @Override
    public void anonymizeAccountData(UUID accountId) {
        proposalPrivacy.anonymizeProposalsByRequesterAccount(accountId);
    }

    private static Entry toSectionEntry(OptProposalPrivacyEntry entry) {
        List<Field> fields = entry.fields().stream()
                .map(f -> new Field(f.key(), f.value()))
                .toList();
        return new Entry(fields);
    }
}