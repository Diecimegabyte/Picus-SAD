package picus.communications.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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

        CommunicationAttachment first = repository.save(
                new CommunicationAttachment(communicationId, "guida.pdf", "application/pdf", pdfBytes, uploaderId));
        CommunicationAttachment second = repository.save(
                new CommunicationAttachment(communicationId, "modulo.docx", null, docxBytes, uploaderId));

        CommunicationAttachment reloaded = repository.findByIdAndCommunicationId(first.getId(), communicationId)
                .orElseThrow();
        assertThat(reloaded.getFileName()).isEqualTo("guida.pdf");
        assertThat(reloaded.getContentType()).isEqualTo("application/pdf");
        assertThat(reloaded.getSizeBytes()).isEqualTo(pdfBytes.length);
        assertThat(reloaded.getContent()).isEqualTo(pdfBytes);

        // Ricerca con communicationId diverso restituisce vuoto (ADR-010 §6)
        assertThat(repository.findByIdAndCommunicationId(first.getId(), otherCommunicationId)).isEmpty();

        // Due salvataggi nello stesso istante pareggiano su uploadedAt: decide l'id, come nella query.
        List<CommunicationAttachment> expected = new java.util.ArrayList<>(List.of(first, second));
        expected.sort(java.util.Comparator.comparing(CommunicationAttachment::getUploadedAt)
                .thenComparing(CommunicationAttachment::getId));
        List<CommunicationAttachmentRepository.Summary> singleList =
                repository.findByCommunicationIdOrderByUploadedAtAscIdAsc(communicationId);
        assertThat(singleList).extracting(CommunicationAttachmentRepository.Summary::getId)
                .containsExactly(expected.get(0).getId(), expected.get(1).getId());

        List<CommunicationAttachmentRepository.Summary> batchList =
                repository.findByCommunicationIdInOrderByUploadedAtAscIdAsc(List.of(communicationId));
        assertThat(batchList).extracting(CommunicationAttachmentRepository.Summary::getFileName)
                .containsExactly(expected.get(0).getFileName(), expected.get(1).getFileName());
        assertThat(batchList).extracting(CommunicationAttachmentRepository.Summary::getSizeBytes)
                .containsExactly(expected.get(0).getSizeBytes(), expected.get(1).getSizeBytes());
    }
}