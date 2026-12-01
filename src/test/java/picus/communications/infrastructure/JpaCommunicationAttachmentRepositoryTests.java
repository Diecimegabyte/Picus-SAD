package picus.communications.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.domain.CommunicationAttachment;
import picus.communications.domain.CommunicationAttachmentRepository;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:comm-attachments-jpa")
@Transactional
class JpaCommunicationAttachmentRepositoryTests {

    @Autowired
    private CommunicationAttachmentRepository repository;

    @Test
    void persistsAndReloadsBinaryAttachmentsScopedToCommunication() {
        UUID communicationId = UUID.randomUUID();
        UUID otherCommunicationId = UUID.randomUUID();
        UUID uploaderId = UUID.randomUUID();
        byte[] pdfBytes = "%PDF-1.7\ndocumento-di-prova".getBytes(StandardCharsets.UTF_8);
        byte[] docxBytes = new byte[] {0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x06, 0x00};

        // Stesso istante e id fissi: il pareggio su uploadedAt è certo e lo decide l'id, nell'ordine del database
        // (byte senza segno). UUID.compareTo, con segno, metterebbe 8000... prima di 0000...
        Instant sameInstant = Instant.parse("2026-01-01T12:00:00Z");
        CommunicationAttachment first = repository.save(fixture(
                new CommunicationAttachment(communicationId, "guida.pdf", "application/pdf", pdfBytes, uploaderId),
                "00000000-0000-0000-0000-000000000001", sameInstant));
        CommunicationAttachment second = repository.save(fixture(
                new CommunicationAttachment(communicationId, "modulo.docx", null, docxBytes, uploaderId),
                "80000000-0000-0000-0000-000000000001", sameInstant));

        CommunicationAttachment reloaded = repository.findByIdAndCommunicationId(first.getId(), communicationId)
                .orElseThrow();
        assertThat(reloaded.getFileName()).isEqualTo("guida.pdf");
        assertThat(reloaded.getContentType()).isEqualTo("application/pdf");
        assertThat(reloaded.getSizeBytes()).isEqualTo(pdfBytes.length);
        assertThat(reloaded.getContent()).isEqualTo(pdfBytes);

        // Ricerca con communicationId diverso restituisce vuoto (ADR-010 §6)
        assertThat(repository.findByIdAndCommunicationId(first.getId(), otherCommunicationId)).isEmpty();

        List<CommunicationAttachmentRepository.Summary> singleList =
                repository.findByCommunicationIdOrderByUploadedAtAscIdAsc(communicationId);
        assertThat(singleList).extracting(CommunicationAttachmentRepository.Summary::getId)
                .containsExactly(first.getId(), second.getId());

        List<CommunicationAttachmentRepository.Summary> batchList =
                repository.findByCommunicationIdInOrderByUploadedAtAscIdAsc(List.of(communicationId));
        assertThat(batchList).extracting(CommunicationAttachmentRepository.Summary::getFileName)
                .containsExactly("guida.pdf", "modulo.docx");
        assertThat(batchList).extracting(CommunicationAttachmentRepository.Summary::getSizeBytes)
                .containsExactly((long) pdfBytes.length, (long) docxBytes.length);
    }

    private static CommunicationAttachment fixture(CommunicationAttachment attachment, String id, Instant uploadedAt) {
        // Solo fixture: stabilisce id e data senza setter nel modello di produzione.
        ReflectionTestUtils.setField(attachment, "id", UUID.fromString(id));
        ReflectionTestUtils.setField(attachment, "uploadedAt", uploadedAt);
        return attachment;
    }
}