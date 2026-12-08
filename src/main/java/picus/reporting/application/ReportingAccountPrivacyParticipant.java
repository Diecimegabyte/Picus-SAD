package picus.reporting.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.AccountDataSection;
import picus.identity.api.AccountDataSection.Entry;
import picus.identity.api.AccountDataSection.Field;
import picus.identity.api.AccountPrivacyParticipant;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;

/**
 * Partecipante privacy per il modulo {@code reporting} (#175): esporta le schede trimestrali
 * dell'operatore ed esegue l'anonimizzazione selettiva ex art. 17.3.b GDPR eliminando le bozze
 * e ripulendo i dati anagrafici dalle schede inviate senza alterare i conteggi aggregati.
 */
@Component
@RequiredArgsConstructor
public class ReportingAccountPrivacyParticipant implements AccountPrivacyParticipant {

    private final OperatorQuarterlySheetRepository sheets;

    @Override
    @Transactional(readOnly = true)
    public AccountDataSection exportAccountData(UUID accountId, UUID organizationId) {
        List<OperatorQuarterlySheet> list = sheets.findByOperatorAccountIdOrderByQuarterDesc(accountId);
        List<Entry> entries = new ArrayList<>(list.size());
        for (OperatorQuarterlySheet sheet : list) {
            List<Field> fields = new ArrayList<>();
            fields.add(new Field("sheetId", sheet.getId().toString()));
            fields.add(new Field("quarter", sheet.getQuarter().code()));
            fields.add(new Field("status", sheet.getStatus().name()));
            addIfPresent(fields, "firstName", sheet.getFirstName());
            addIfPresent(fields, "lastName", sheet.getLastName());
            addIfPresent(fields, "birthPlace", sheet.getBirthPlace());
            addIfPresent(fields, "birthDate", sheet.getBirthDate());
            addIfPresent(fields, "taxCode", sheet.getTaxCode());
            addIfPresent(fields, "operatorType", sheet.getOperatorType());
            addIfPresent(fields, "contractType", sheet.getContractType());
            addIfPresent(fields, "contractLevel", sheet.getContractLevel());
            addIfPresent(fields, "hourlyGrossCost", sheet.getHourlyGrossCost());
            addIfPresent(fields, "hoursWorked", sheet.getHoursWorked());
            addIfPresent(fields, "assistedHouseholdsCount", sheet.getAssistedHouseholdsCount());
            addIfPresent(fields, "totalBeneficiariesCount", sheet.getTotalBeneficiariesCount());
            addIfPresent(fields, "directAccessCount", sheet.getDirectAccessCount());
            addIfPresent(fields, "serviceNetworkNotes", sheet.getServiceNetworkNotes());
            addIfPresent(fields, "signatureName", sheet.getSignatureName());
            addIfPresent(fields, "signedAt", sheet.getSignedAt());
            addIfPresent(fields, "submittedAt", sheet.getSubmittedAt());
            entries.add(new Entry(List.copyOf(fields)));
        }
        return new AccountDataSection("reporting_sheets", List.copyOf(entries));
    }

    @Override
    @Transactional
    public void anonymizeAccountData(UUID accountId) {
        Instant now = Instant.now();
        for (OperatorQuarterlySheet sheet : sheets.findByOperatorAccountIdOrderByQuarterDesc(accountId)) {
            if (sheet.isSubmitted()) {
                sheet.anonymizePersonalData(accountId, now);
                sheets.save(sheet);
            } else {
                sheets.delete(sheet);
            }
        }

    }

    @Override
    @Transactional
    public void anonymizeAccountDataForRetention(UUID accountId) {
        // Schede trimestrali hanno una scadenza autonoma, applicata da ReportingRetentionService.
    }

    private static void addIfPresent(List<Field> fields, String key, Object value) {
        if (value != null) {
            fields.add(new Field(key, value.toString()));
        }
    }
}