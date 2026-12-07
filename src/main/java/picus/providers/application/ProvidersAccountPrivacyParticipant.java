package picus.providers.application;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.AccountDataSection;
import picus.identity.api.AccountDataSection.Entry;
import picus.identity.api.AccountDataSection.Field;
import picus.identity.api.AccountPrivacyParticipant;
import picus.providers.domain.OperatorSheet;
import picus.providers.domain.OperatorSheetRepository;
import picus.providers.domain.Provider;
import picus.providers.domain.ProviderRepository;

/**
 * Partecipante privacy per il modulo {@code providers} (#175): esporta e anonimizza/rimuove
 * la scheda operatore e il nominativo del profilo erogatore associati all'account, preservando
 * gli identificativi necessari alle pratiche.
 */
@Component
@RequiredArgsConstructor
public class ProvidersAccountPrivacyParticipant implements AccountPrivacyParticipant {

    private final OperatorSheetRepository operatorSheets;
    private final ProviderRepository providers;

    @Override
    @Transactional(readOnly = true)
    public AccountDataSection exportAccountData(UUID accountId, UUID organizationId) {
        List<Entry> entries = new ArrayList<>();
        operatorSheets.findByAccountUserId(accountId).ifPresent(sheet -> {
            List<Field> fields = new ArrayList<>(List.of(
                    new Field("sheetId", sheet.getId().toString()),
                    new Field("providerId", sheet.getProviderId().toString()),
                    new Field("category", sheet.getCategory().name()),
                    new Field("qualification", sheet.getQualification()),
                    new Field("inPerson", Boolean.toString(sheet.isInPerson())),
                    new Field("remote", Boolean.toString(sheet.isRemote()))));
            providers.findById(sheet.getProviderId())
                    .ifPresent(provider -> fields.add(new Field("providerDisplayName", provider.getDisplayName())));
            entries.add(new Entry(List.copyOf(fields)));
        });
        for (Provider provider : providers.findByAccountUserId(accountId)) {
            entries.add(new Entry(List.of(
                    new Field("providerId", provider.getId().toString()),
                    new Field("providerDisplayName", provider.getDisplayName()),
                    new Field("kind", provider.getKind().name()),
                    new Field("municipality", provider.getMunicipality()))));
        }
        return new AccountDataSection("providers_operator_sheets", List.copyOf(entries));
    }

    @Override
    @Transactional
    public void anonymizeAccountData(UUID accountId) {
        Set<UUID> providerIds = new LinkedHashSet<>();
        operatorSheets.findByAccountUserId(accountId).ifPresent(sheet -> {
            providerIds.add(sheet.getProviderId());
            operatorSheets.delete(sheet);
        });
        for (Provider provider : providers.findByAccountUserId(accountId)) {
            providerIds.add(provider.getId());
        }
        for (UUID providerId : providerIds) {
            providers.findById(providerId).ifPresent(provider -> {
                provider.anonymizeDisplayName();
                providers.save(provider);
            });
        }
    }
}