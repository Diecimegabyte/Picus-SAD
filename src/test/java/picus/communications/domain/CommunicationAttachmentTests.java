package picus.communications.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import picus.communications.application.AttachmentDownload;
import picus.communications.application.AttachmentMetadata;
import picus.communications.application.AttachmentUpload;

class CommunicationAttachmentTests {

    private static final UUID COMM_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID USER_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    @Test
    void acceptsValidPdfDocxAndXlsxAndSanitizesFileName() {
        byte[] pdfBytes = "%PDF-1.7\ncontenuto".getBytes(StandardCharsets.UTF_8);
        byte[] zipBytes = new byte[] {0x50, 0x4B, 0x03, 0x04, 0x14, 0x00};

        CommunicationAttachment pdf = new CommunicationAttachment(
                COMM_ID, "..\\cartella/circolare-2026.pdf", "application/pdf; charset=utf-8", pdfBytes, USER_ID);
        CommunicationAttachment docx = new CommunicationAttachment(
                COMM_ID, "modulo.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", zipBytes, USER_ID);
        CommunicationAttachment xlsx = new CommunicationAttachment(
                COMM_ID, "riepilogo.XLSX", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", zipBytes, USER_ID);

        assertThat(pdf.getFileName()).isEqualTo("circolare-2026.pdf");
        assertThat(pdf.getContentType()).isEqualTo("application/pdf");
        assertThat(pdf.getSizeBytes()).isEqualTo(pdfBytes.length);
        assertThat(pdf.getContent()).isEqualTo(pdfBytes);

        assertThat(docx.getContentType())
                .isEqualTo("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        assertThat(xlsx.getContentType())
                .isEqualTo("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    @Test
    void protectsBinaryContentWithDefensiveCopies() {
        byte[] original = "%PDF-1.4\ntest".getBytes(StandardCharsets.UTF_8);
        CommunicationAttachment entity = new CommunicationAttachment(
                COMM_ID, "doc.pdf", "application/pdf", original, USER_ID);

        original[0] = 'X';
        assertThat(entity.getContent()[0]).isEqualTo((byte) '%');

        byte[] readBack = entity.getContent();
        readBack[0] = 'Y';
        assertThat(entity.getContent()[0]).isEqualTo((byte) '%');

        AttachmentUpload upload = new AttachmentUpload("doc.pdf", "application/pdf", 5, original);
        original[1] = 'Z';
        assertThat(upload.content()[1]).isEqualTo((byte) 'P');

        AttachmentDownload download = new AttachmentDownload(UUID.randomUUID(), "doc.pdf", "application/pdf", 5, original);
        original[2] = 'W';
        assertThat(download.content()[2]).isEqualTo((byte) 'D');
    }

    @Test
    void acceptsFileOfExactlyTenMegabytesAndRejectsLargerOnes() {
        int tenMb = 10 * 1024 * 1024;
        byte[] exactLimit = new byte[tenMb];
        System.arraycopy("%PDF-1.5".getBytes(StandardCharsets.US_ASCII), 0, exactLimit, 0, 8);

        CommunicationAttachment valid = new CommunicationAttachment(
                COMM_ID, "limite-esatto.pdf", "application/pdf", exactLimit, USER_ID);
        assertThat(valid.getSizeBytes()).isEqualTo(tenMb);

        byte[] overLimit = new byte[tenMb + 1];
        System.arraycopy("%PDF-1.5".getBytes(StandardCharsets.US_ASCII), 0, overLimit, 0, 8);

        assertThatThrownBy(() -> new CommunicationAttachment(
                COMM_ID, "troppo-grande.pdf", "application/pdf", overLimit, USER_ID))
                .isInstanceOf(InvalidAttachmentException.class)
                .hasMessageContaining("10 MB");
    }

    @Test
    void rejectsEmptyOrMalformedFilesAndUnsupportedExtensions() {
        byte[] pdfBytes = "%PDF-1.4".getBytes(StandardCharsets.US_ASCII);

        assertThatThrownBy(() -> new CommunicationAttachment(COMM_ID, "vuoto.pdf", "application/pdf", new byte[0], USER_ID))
                .isInstanceOf(InvalidAttachmentException.class);

        assertThatThrownBy(() -> new CommunicationAttachment(COMM_ID, "eseguibile.exe", "application/octet-stream", pdfBytes, USER_ID))
                .isInstanceOf(InvalidAttachmentException.class)
                .hasMessageContaining("PDF, DOCX, XLSX");

        assertThatThrownBy(() -> new CommunicationAttachment(COMM_ID, "falso.pdf", "text/plain", pdfBytes, USER_ID))
                .isInstanceOf(InvalidAttachmentException.class)
                .hasMessageContaining("MIME");

        assertThatThrownBy(() -> new CommunicationAttachment(
                COMM_ID, "camuffato.pdf", "application/pdf", "testo-in-chiaro".getBytes(StandardCharsets.UTF_8), USER_ID))
                .isInstanceOf(InvalidAttachmentException.class)
                .hasMessageContaining("PDF");

        assertThatThrownBy(() -> new CommunicationAttachment(
                COMM_ID, "camuffato.docx", null, "non-uno-zip".getBytes(StandardCharsets.UTF_8), USER_ID))
                .isInstanceOf(InvalidAttachmentException.class)
                .hasMessageContaining("DOCX");
    }

    @Test
    void rejectsBlankOrTraversalFileNamesAndFormatsSizes() {
        byte[] pdfBytes = "%PDF-1.4".getBytes(StandardCharsets.US_ASCII);

        assertThatThrownBy(() -> new CommunicationAttachment(COMM_ID, "   ", "application/pdf", pdfBytes, USER_ID))
                .isInstanceOf(InvalidAttachmentException.class);

        assertThatThrownBy(() -> new CommunicationAttachment(COMM_ID, "..", "application/pdf", pdfBytes, USER_ID))
                .isInstanceOf(InvalidAttachmentException.class);

        String longName = "a".repeat(252) + ".pdf";
        assertThatThrownBy(() -> new CommunicationAttachment(COMM_ID, longName, "application/pdf", pdfBytes, USER_ID))
                .isInstanceOf(InvalidAttachmentException.class);

        assertThat(new AttachmentMetadata(UUID.randomUUID(), COMM_ID, "a.pdf", "application/pdf", 512, Instant.now())
                .formattedSize()).isEqualTo("512 B");
        assertThat(new AttachmentMetadata(UUID.randomUUID(), COMM_ID, "b.pdf", "application/pdf", 2048, Instant.now())
                .formattedSize()).isEqualTo("2 KB");
        assertThat(new AttachmentMetadata(UUID.randomUUID(), COMM_ID, "c.pdf", "application/pdf", 3 * 1024 * 1024, Instant.now())
                .formattedSize()).isEqualTo("3.0 MB");
    }
}