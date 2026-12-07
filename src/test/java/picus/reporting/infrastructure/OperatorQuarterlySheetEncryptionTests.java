package picus.reporting.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import picus.reporting.domain.OperatorContractLevel;
import picus.reporting.domain.OperatorContractType;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.ServiceNetworkNode;
import picus.shared.domain.SensitiveStringConverter;

@DataJpaTest
class OperatorQuarterlySheetEncryptionTests {

    @Autowired
    private JpaOperatorQuarterlySheetRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void sensitiveFieldsAreEncryptedAtRestInDatabaseColumnsAndDecryptedWhenLoaded() {
        UUID operatorId = UUID.randomUUID();
        ReportingQuarter quarter = ReportingQuarter.of(LocalDate.of(2026, 5, 10));
        Instant now = Instant.parse("2026-07-02T10:00:00Z");
        LocalDate today = LocalDate.of(2026, 7, 2);
        String longSignature = "Dott.ssa Maria Giovanna Dell'Acqua-Sant'Angelo " + "È".repeat(100);
        String prefixedBirthPlace = SensitiveStringConverter.CIPHER_PREFIX + "Caserta-letterale";

        OperatorSheetContent content = new OperatorSheetContent(
                "Mario",
                "Rossi",
                prefixedBirthPlace,
                LocalDate.of(1985, 8, 1),
                "RSSMRA85M01B963Z",
                OperatorEmploymentType.INTERNO,
                OperatorContractType.CO_CO_CO,
                OperatorContractLevel.D1,
                new BigDecimal("25.00"),
                new BigDecimal("120.00"),
                10,
                18,
                4,
                Map.of(
                        RecipientCategory.DONNE, 10,
                        RecipientCategory.UOMINI, 8,
                        RecipientCategory.ETA_UNDER_18, 4,
                        RecipientCategory.ETA_18_29, 5,
                        RecipientCategory.ETA_30_64, 6,
                        RecipientCategory.ETA_OVER_65, 3),
                Set.of(ServiceNetworkNode.SERVIZI_SOCIALI_COMUNALI),
                "Attività territoriale regolare",
                true,
                longSignature);

        OperatorQuarterlySheet sheet = OperatorQuarterlySheet.draft(
                operatorId, quarter, content, operatorId, now, today);
        sheet.submit(content, operatorId, now, today);
        repository.saveAndFlush(sheet);
        entityManager.clear();

        Object[] rawColumns = (Object[]) entityManager.createNativeQuery(
                        "SELECT first_name, last_name, birth_place, tax_code, signature_name "
                                + "FROM operator_quarterly_sheets WHERE id = :id")
                .setParameter("id", sheet.getId())
                .getSingleResult();

        assertThat((String) rawColumns[0]).startsWith(SensitiveStringConverter.CIPHER_PREFIX).doesNotContain("Mario");
        assertThat((String) rawColumns[1]).startsWith(SensitiveStringConverter.CIPHER_PREFIX).doesNotContain("Rossi");
        assertThat((String) rawColumns[2])
                .startsWith(SensitiveStringConverter.CIPHER_PREFIX)
                .isNotEqualTo(prefixedBirthPlace)
                .doesNotContain("Caserta-letterale");
        assertThat((String) rawColumns[3]).startsWith(SensitiveStringConverter.CIPHER_PREFIX).doesNotContain("RSSMRA85M01B963Z");
        assertThat((String) rawColumns[4]).startsWith(SensitiveStringConverter.CIPHER_PREFIX).doesNotContain("Maria Giovanna");

        OperatorQuarterlySheet reloaded = repository.findById(sheet.getId()).orElseThrow();
        assertThat(reloaded.getFirstName()).isEqualTo("Mario");
        assertThat(reloaded.getLastName()).isEqualTo("Rossi");
        assertThat(reloaded.getBirthPlace()).isEqualTo(prefixedBirthPlace);
        assertThat(reloaded.getTaxCode()).isEqualTo("RSSMRA85M01B963Z");
        assertThat(reloaded.getSignatureName()).isEqualTo(longSignature);
    }
}