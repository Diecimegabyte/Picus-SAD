package picus.reporting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class OperatorQuarterlySheetTests {

    private static final UUID OPERATOR = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000002");
    private static final ReportingQuarter Q3 = new ReportingQuarter(2026, 3);
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 5);

    private static OperatorSheetContent validCompleteContent() {
        return new OperatorSheetContent(
                "Mario",
                "Rossi",
                "rssmra85m01f839s",
                OperatorEmploymentType.ESTERNO_TERRITORIO,
                OperatorContractType.CO_CO_CO,
                OperatorContractLevel.D1,
                new BigDecimal("25.50"),
                new BigDecimal("120.00"),
                14,
                22,
                6,
                Map.ofEntries(
                        Map.entry(RecipientCategory.DONNE, 12),
                        Map.entry(RecipientCategory.UOMINI, 10),
                        Map.entry(RecipientCategory.ETA_UNDER_18, 4),
                        Map.entry(RecipientCategory.ETA_18_29, 5),
                        Map.entry(RecipientCategory.ETA_30_64, 9),
                        Map.entry(RecipientCategory.ETA_OVER_65, 4),
                        Map.entry(RecipientCategory.CITTADINI_PAESI_TERZI, 3),
                        Map.entry(RecipientCategory.STRANIERI_E_MINORANZE, 6),
                        Map.entry(RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 8),
                        Map.entry(RecipientCategory.NUCLEI_SERVIZI_PRIVATI, 4),
                        Map.entry(RecipientCategory.SENZA_DIMORA, 0)),
                Set.of(ServiceNetworkNode.SERVIZI_SOCIALI_COMUNALI, ServiceNetworkNode.ASL_SERVIZI_SANITARI),
                "Raccordo settimanale con l'ambito sociale territoriale.",
                true,
                "Mario Rossi");
    }

    private static OperatorSheetContent withTaxCode(OperatorSheetContent base, String taxCode) {
        return new OperatorSheetContent(
                base.firstName(), base.lastName(), taxCode,
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                base.assistedHouseholdsCount(), base.totalBeneficiariesCount(), base.directAccessCount(),
                base.categoryCounts(), base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi");
    }

    @Test
    void partialDraftSavesAndUpdatesWithoutRequiringAllSections() {
        Instant t1 = Instant.parse("2026-10-02T09:00:00Z");
        Instant t2 = Instant.parse("2026-10-03T11:30:00Z");

        OperatorSheetContent partial = new OperatorSheetContent(
                "Mario", "Rossi", null,
                OperatorEmploymentType.INTERNO, null, null,
                new BigDecimal("22.5"), null,
                null, null, null,
                Map.of(RecipientCategory.DONNE, 4, RecipientCategory.UOMINI, 0),
                Set.of(), null, false, null);

        OperatorQuarterlySheet sheet = OperatorQuarterlySheet.draft(OPERATOR, Q3, partial, OPERATOR, t1, TODAY);
        assertThat(sheet.getStatus()).isEqualTo(SubmissionStatus.DRAFT);
        assertThat(sheet.isSubmitted()).isFalse();
        assertThat(sheet.getTaxCode()).isNull();
        assertThat(sheet.getCategoryEntries()).hasSize(1);
        assertThat(sheet.countFor(RecipientCategory.DONNE)).isEqualTo(4);
        assertThat(sheet.estimatedTotalGrossCost()).isNull();

        OperatorSheetContent complete = validCompleteContent();
        sheet.updateDraft(complete, OTHER, t2, TODAY);
        assertThat(sheet.getTaxCode()).isEqualTo("RSSMRA85M01F839S");
        assertThat(sheet.estimatedTotalGrossCost()).isEqualByComparingTo("3060.00");
        assertThat(sheet.getUpdatedAt()).isEqualTo(t2);
        assertThat(sheet.getUpdatedByAccountId()).isEqualTo(OTHER);
    }

    @Test
    void identicalRetryOfASheetSubmittedWithOlderRulesStaysIdempotent() {
        // Scheda inviata prima della #174: codice fiscale con il carattere di controllo sbagliato (quello giusto è S)
        // e un recapito nelle note che il filtro di allora non riconosceva. Le regole nuove valgono solo per il
        // passaggio da bozza a inviata: il reinvio identico risponde «già inviata», le modifiche restano rifiutate.
        Instant submittedAt = Instant.parse("2026-10-02T09:00:00Z");
        OperatorQuarterlySheet sheet =
                OperatorQuarterlySheet.draft(OPERATOR, Q3, validCompleteContent(), OPERATOR, submittedAt, TODAY);
        sheet.submit(validCompleteContent(), OPERATOR, submittedAt, TODAY);
        String legacyNotes = "Raccordo con lo sportello, recapito \"nome cognome\"@example.org";
        ReflectionTestUtils.setField(sheet, "taxCode", "RSSMRA85M01F839K");
        ReflectionTestUtils.setField(sheet, "serviceNetworkNotes", legacyNotes);
        OperatorSheetContent legacy = sheet.toContent();
        assertThat(legacy.taxCode()).isEqualTo("RSSMRA85M01F839K");
        assertThat(legacy.serviceNetworkNotes()).isEqualTo(legacyNotes);

        assertThat(sheet.submit(legacy, OTHER, Instant.parse("2026-10-10T10:00:00Z"), TODAY)).isFalse();
        assertThat(sheet.getSubmittedAt()).isEqualTo(submittedAt);
        assertThatThrownBy(() -> sheet.submit(withTaxCode(legacy, "RSSMRA85M01F839S"), OTHER,
                Instant.parse("2026-10-10T10:00:00Z"), TODAY))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("già stata inviata");
    }

    @Test
    void submitLocksSheetTracksDeadlineAndKeepsIdenticalRetryIdempotent() {
        Instant t1 = Instant.parse("2026-10-02T09:00:00Z");
        Instant onTimeSubmit = Instant.parse("2026-10-07T16:00:00Z"); // 2026-Q3 deadline (+7d) = 2026-10-07
        Instant retryTime = Instant.parse("2026-10-10T10:00:00Z");

        OperatorSheetContent content = validCompleteContent();
        OperatorQuarterlySheet sheet = OperatorQuarterlySheet.draft(OPERATOR, Q3, content, OPERATOR, t1, TODAY);

        assertThat(sheet.submit(content, OPERATOR, onTimeSubmit, TODAY)).isTrue();
        assertThat(sheet.isSubmitted()).isTrue();
        assertThat(sheet.getSignedAt()).isEqualTo(onTimeSubmit);
        assertThat(sheet.getSubmittedAt()).isEqualTo(onTimeSubmit);
        assertThat(sheet.isSubmittedLate(7)).isFalse();

        // Stessi valori con scala diversa su BigDecimal (25.5 vs 25.50): idempotente
        OperatorSheetContent sameValuesDifferentScale = new OperatorSheetContent(
                content.firstName(), content.lastName(),
                content.taxCode(), content.operatorType(), content.contractType(), content.contractLevel(),
                new BigDecimal("25.5"), new BigDecimal("120"),
                content.assistedHouseholdsCount(), content.totalBeneficiariesCount(), content.directAccessCount(),
                content.categoryCounts(), content.networkNodes(), content.serviceNetworkNotes(),
                true, "Mario Rossi");
        assertThat(sheet.submit(sameValuesDifferentScale, OTHER, retryTime, TODAY)).isFalse();
        assertThat(sheet.getSubmittedAt()).isEqualTo(onTimeSubmit);

        // Modifica dopo l'invio -> rifiuto esplicito
        OperatorSheetContent modified = new OperatorSheetContent(
                content.firstName(), content.lastName(),
                content.taxCode(), content.operatorType(), content.contractType(), content.contractLevel(),
                content.hourlyGrossCost(), new BigDecimal("130.00"),
                content.assistedHouseholdsCount(), content.totalBeneficiariesCount(), content.directAccessCount(),
                content.categoryCounts(), content.networkNodes(), content.serviceNetworkNotes(),
                true, "Mario Rossi");
        assertThatThrownBy(() -> sheet.submit(modified, OTHER, retryTime, TODAY))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("già stata inviata");
        assertThatThrownBy(() -> sheet.updateDraft(modified, OTHER, retryTime, TODAY))
                .isInstanceOf(IllegalStateException.class);
        assertThat(sheet.getHoursWorked()).isEqualByComparingTo("120.00");

        // Verifica invio oltre scadenza
        Instant lateInstant = Instant.parse("2026-10-08T08:00:00Z");
        OperatorQuarterlySheet lateSheet = OperatorQuarterlySheet.draft(OTHER, Q3, content, OTHER, t1, TODAY);
        lateSheet.submit(content, OTHER, lateInstant, TODAY);
        assertThat(lateSheet.isSubmittedLate(7)).isTrue();
    }

    @Test
    void validatesFormatsInconsistenciesAndMandatoryFieldsOnSubmit() {
        Instant now = Instant.parse("2026-10-05T10:00:00Z");
        OperatorSheetContent base = validCompleteContent();

        // Codice fiscale non valido
        OperatorSheetContent badTaxCode = new OperatorSheetContent(
                base.firstName(), base.lastName(), "123",
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                base.assistedHouseholdsCount(), base.totalBeneficiariesCount(), base.directAccessCount(),
                base.categoryCounts(), base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi");
        assertThatThrownBy(() -> OperatorQuarterlySheet.draft(OPERATOR, Q3, badTaxCode, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("codice fiscale");

        // #174: luogo e data di nascita si ricavano dal codice fiscale. La bozza accetta il formato,
        // l'invio vuole il carattere di controllo giusto e una data esistente.
        OperatorSheetContent wrongCheckCharacter = withTaxCode(base, "RSSMRA85M01F839K");
        OperatorQuarterlySheet wrongCheckDraft =
                OperatorQuarterlySheet.draft(OPERATOR, Q3, wrongCheckCharacter, OPERATOR, now, TODAY);
        assertThatThrownBy(() -> wrongCheckDraft.submit(wrongCheckCharacter, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("carattere di controllo");
        OperatorSheetContent impossibleBirthDate = withTaxCode(base, "RSSMRA85B31F839D"); // 31 febbraio
        OperatorQuarterlySheet impossibleDraft =
                OperatorQuarterlySheet.draft(OPERATOR, Q3, impossibleBirthDate, OPERATOR, now, TODAY);
        assertThatThrownBy(() -> impossibleDraft.submit(impossibleBirthDate, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("data di nascita");

        // Accessi diretti > totale destinatari
        OperatorSheetContent badDirectAccess = new OperatorSheetContent(
                base.firstName(), base.lastName(), base.taxCode(),
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                10, 5, 6,
                base.categoryCounts(), base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi");
        assertThatThrownBy(() -> OperatorQuarterlySheet.draft(OPERATOR, Q3, badDirectAccess, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("accessi diretti");

        // Esponente estremo su BigDecimal -> rifiutato prima di allocare cifre in setScale
        assertThatThrownBy(() -> new OperatorSheetContent(
                base.firstName(), base.lastName(), base.taxCode(),
                base.operatorType(), base.contractType(), base.contractLevel(),
                new BigDecimal("1E999999999"), base.hoursWorked(),
                base.assistedHouseholdsCount(), base.totalBeneficiariesCount(), base.directAccessCount(),
                base.categoryCounts(), base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("costo orario lordo");

        // Nuclei familiari > totale destinatari
        OperatorSheetContent badHouseholds = new OperatorSheetContent(
                base.firstName(), base.lastName(), base.taxCode(),
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                50, 10, 2,
                base.categoryCounts(), base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi");
        assertThatThrownBy(() -> OperatorQuarterlySheet.draft(OPERATOR, Q3, badHouseholds, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("nuclei familiari");

        // NESSUN_RACCORDO combinato con altri nodi
        OperatorSheetContent contradictoryNodes = new OperatorSheetContent(
                base.firstName(), base.lastName(), base.taxCode(),
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                base.assistedHouseholdsCount(), base.totalBeneficiariesCount(), base.directAccessCount(),
                base.categoryCounts(),
                Set.of(ServiceNetworkNode.NESSUN_RACCORDO, ServiceNetworkNode.SERVIZI_SOCIALI_COMUNALI),
                base.serviceNetworkNotes(), true, "Mario Rossi");
        assertThatThrownBy(() -> OperatorQuarterlySheet.draft(OPERATOR, Q3, contradictoryNodes, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Nessun raccordo");

        // Categoria > totale destinatari finali su submit
        OperatorSheetContent badCategory = new OperatorSheetContent(
                base.firstName(), base.lastName(), base.taxCode(),
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                3, 5, 2,
                Map.of(RecipientCategory.DONNE, 6), base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi");
        OperatorQuarterlySheet draft = OperatorQuarterlySheet.draft(OPERATOR, Q3, base, OPERATOR, now, TODAY);
        assertThatThrownBy(() -> draft.submit(badCategory, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("superare il totale dei destinatari finali");

        // Firma mancante su submit
        OperatorSheetContent unsigned = new OperatorSheetContent(
                base.firstName(), base.lastName(), base.taxCode(),
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                base.assistedHouseholdsCount(), base.totalBeneficiariesCount(), base.directAccessCount(),
                base.categoryCounts(), base.networkNodes(), base.serviceNetworkNotes(), false, "Mario Rossi");
        assertThatThrownBy(() -> draft.submit(unsigned, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("firma dell'operatore");

        // Codice fiscale con omocodia valido (es. sostituzione cifre con lettere L-V)
        OperatorSheetContent omocodiaContent = new OperatorSheetContent(
                base.firstName(), base.lastName(), "RSSMRA85M0MF83VZ",
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                base.assistedHouseholdsCount(), base.totalBeneficiariesCount(), base.directAccessCount(),
                base.categoryCounts(), base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi");
        OperatorQuarterlySheet omocodiaSheet = OperatorQuarterlySheet.draft(OPERATOR, Q3, omocodiaContent, OPERATOR, now, TODAY);
        assertThat(omocodiaSheet.getTaxCode()).isEqualTo("RSSMRA85M0MF83VZ");
        assertThat(omocodiaSheet.submit(omocodiaContent, OPERATOR, now, TODAY)).isTrue();

        // Codice fiscale con lettera non ammessa in omocodia ('O') -> rifiutato
        OperatorSheetContent invalidOmocodia = new OperatorSheetContent(
                base.firstName(), base.lastName(), "RSSMRA85M0OF839K",
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                base.assistedHouseholdsCount(), base.totalBeneficiariesCount(), base.directAccessCount(),
                base.categoryCounts(), base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi");
        assertThatThrownBy(() -> OperatorQuarterlySheet.draft(OPERATOR, Q3, invalidOmocodia, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("codice fiscale");

// QS-03: codice fiscale valido, con checksum errato, omocodico o email nelle note -> rifiutato in bozza e all'invio
        for (String candidateNote : java.util.List.of(
                "Raccordo per assistito RSSMRA80A01H501U presso i servizi comunali.",
                "Raccordo per assistito RSSMRA80A01H501R presso i servizi comunali.",
                "Raccordo per assistito rssmra85t10a56nh presso i servizi comunali.",
                "Raccordo per assistito, contatto mario.rossi@example.org.",
                "Raccordo per assistito, contatto utente@dominio.xn--p1ai.",
                "Raccordo per assistito, contatto info@caffè.example.",
                "Raccordo per assistito, contatto info@col·legi.example.",
                "Raccordo per assistito, contatto \"nome cognome\"@example.org.",
                "Raccordo per assistito, contatto nome@[192.0.2.1].",
                "Raccordo per assistito, contatto nome@[IPv6:2001:db8::1].")) {
            OperatorSheetContent notesWithTaxCode = new OperatorSheetContent(
                    base.firstName(), base.lastName(), base.taxCode(),
                    base.operatorType(), base.contractType(), base.contractLevel(),
                    base.hourlyGrossCost(), base.hoursWorked(),
                    base.assistedHouseholdsCount(), base.totalBeneficiariesCount(), base.directAccessCount(),
                    base.categoryCounts(), base.networkNodes(),
                    candidateNote, true, "Mario Rossi");
            assertThatThrownBy(() -> OperatorQuarterlySheet.draft(OPERATOR, Q3, notesWithTaxCode, OPERATOR, now, TODAY))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("QS-03");
            assertThatThrownBy(() -> draft.submit(notesWithTaxCode, OPERATOR, now, TODAY))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("QS-03");
        }

        // Normale testo operativo senza codici fiscali né email -> accettato
        OperatorSheetContent validOperationalNotes = new OperatorSheetContent(
                base.firstName(), base.lastName(), base.taxCode(),
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                base.assistedHouseholdsCount(), base.totalBeneficiariesCount(), base.directAccessCount(),
                base.categoryCounts(), base.networkNodes(),
                "Raccordo settimanale con l'ambito sociale territoriale (pratica 2026-Q3-0042).", true, "Mario Rossi");
        OperatorQuarterlySheet validNotesSheet =
                OperatorQuarterlySheet.draft(OPERATOR, Q3, validOperationalNotes, OPERATOR, now, TODAY);
        assertThat(validNotesSheet.getServiceNetworkNotes())
                .isEqualTo("Raccordo settimanale con l'ambito sociale territoriale (pratica 2026-Q3-0042).");

        // Quadratura Genere (Donne + Uomini != totale destinatari): ammessa in bozza, rifiutata all'invio
        OperatorSheetContent wrongGenderSum = new OperatorSheetContent(
                base.firstName(), base.lastName(), base.taxCode(),
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                14, 22, 6,
                Map.of(
                        RecipientCategory.DONNE, 12,
                        RecipientCategory.UOMINI, 9,
                        RecipientCategory.ETA_UNDER_18, 4,
                        RecipientCategory.ETA_18_29, 5,
                        RecipientCategory.ETA_30_64, 9,
                        RecipientCategory.ETA_OVER_65, 4),
                base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi");
        OperatorQuarterlySheet.draft(OPERATOR, Q3, wrongGenderSum, OPERATOR, now, TODAY);
        assertThatThrownBy(() -> draft.submit(wrongGenderSum, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Donne + Uomini");

        // Quadratura Età (somma 4 fasce != totale destinatari): ammessa in bozza, rifiutata all'invio
        OperatorSheetContent wrongAgeSum = new OperatorSheetContent(
                base.firstName(), base.lastName(), base.taxCode(),
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                14, 22, 6,
                Map.of(
                        RecipientCategory.DONNE, 12,
                        RecipientCategory.UOMINI, 10,
                        RecipientCategory.ETA_UNDER_18, 4,
                        RecipientCategory.ETA_18_29, 5,
                        RecipientCategory.ETA_30_64, 9,
                        RecipientCategory.ETA_OVER_65, 2),
                base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi");
        OperatorQuarterlySheet.draft(OPERATOR, Q3, wrongAgeSum, OPERATOR, now, TODAY);
        assertThatThrownBy(() -> draft.submit(wrongAgeSum, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("fasce d'età");

        // Nuclei accompagnati > nuclei familiari incontrati (anche se <= destinatari finali) -> rifiutato all'invio
        OperatorSheetContent tooManyAccompaniedHouseholds = new OperatorSheetContent(
                base.firstName(), base.lastName(), base.taxCode(),
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                5, 22, 6,
                Map.of(
                        RecipientCategory.DONNE, 12,
                        RecipientCategory.UOMINI, 10,
                        RecipientCategory.ETA_UNDER_18, 4,
                        RecipientCategory.ETA_18_29, 5,
                        RecipientCategory.ETA_30_64, 9,
                        RecipientCategory.ETA_OVER_65, 4,
                        RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 6),
                base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi");
        assertThatThrownBy(() -> draft.submit(tooManyAccompaniedHouseholds, OPERATOR, now, TODAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("nuclei familiari incontrati");

        // Totale destinatari = 0 con categorie vuote -> ammesso all'invio
        OperatorSheetContent zeroBeneficiaries = new OperatorSheetContent(
                base.firstName(), base.lastName(), base.taxCode(),
                base.operatorType(), base.contractType(), base.contractLevel(),
                base.hourlyGrossCost(), base.hoursWorked(),
                0, 0, 0,
                Map.of(), base.networkNodes(), base.serviceNetworkNotes(), true, "Mario Rossi");
        OperatorQuarterlySheet zeroSheet = OperatorQuarterlySheet.draft(OTHER, Q3, zeroBeneficiaries, OTHER, now, TODAY);
        assertThat(zeroSheet.submit(zeroBeneficiaries, OTHER, now, TODAY)).isTrue();
    }
}
