package picus.providers.application;

import java.util.List;
import java.util.Optional;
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

/**
 * Partecipante privacy per il modulo {@code providers} (#175): esporta e rimuove l'eventuale scheda
 * operatore associata all'account.
 */
@Component
@RequiredArgsConstructor
public class ProvidersAccountPrivacyParticipant implements AccountPrivacyParticipant {

    private final OperatorSheetRepository operatorSheets;

    @Override
    @Transactional(readOnly = true)
    public AccountDataSection exportAccountData(UUID accountId, UUID organizationId) {
        Optional<OperatorSheet> sheetOpt = operatorSheets.findByAccountUserId(accountId);
        if (sheetOpt.isEmpty()) {
            return new AccountDataSection("providers_operator_sheets", List.of());
        }
        OperatorSheet sheet = sheetOpt.get();
        List<Field> fields = List.of(
                new Field("sheetId", sheet.getId().toString()),
                new Field("providerId", sheet.getProviderId().toString()),
                new Field("category", sheet.getCategory().name()),
                new Field("qualification", sheet.getQualification()),
                new Field("inPerson", Boolean.toString(sheet.isInPerson())),
                new Field("remote", Boolean.toString(sheet.isRemote())));
        return new AccountDataSection("providers_operator_sheets", List.of(new Entry(fields)));
    }

    @Override
    @Transactional
    public void anonymizeAccountData(UUID accountId) {
        operatorSheets.findByAccountUserId(accountId).ifPresent(operatorSheets::delete);
    }
}