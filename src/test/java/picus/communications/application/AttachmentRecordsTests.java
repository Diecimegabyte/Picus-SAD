package picus.communications.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** I record degli allegati si confrontano per contenuto e non lo stampano nei log (#241, QS-03). */
class AttachmentRecordsTests {

    private static final UUID ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");

    @Test
    void uploadsWithTheSameBytesAreEqualAndDifferentBytesAreNot() {
        AttachmentUpload a = upload("Mario Rossi, via Roma 1");
        AttachmentUpload b = upload("Mario Rossi, via Roma 1");

        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
        assertThat(a).isNotEqualTo(upload("Mario Rossi, via Roma 2"));
    }

    @Test
    void downloadsWithTheSameBytesAreEqualAndDifferentBytesAreNot() {
        AttachmentDownload a = download("Mario Rossi, via Roma 1");
        AttachmentDownload b = download("Mario Rossi, via Roma 1");

        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
        assertThat(a).isNotEqualTo(download("Mario Rossi, via Roma 2"));
    }

    @Test
    void toStringShowsTheSizeButNeverTheContent() {
        assertThat(upload("Mario Rossi").toString())
                .contains("elenco.txt", "content=11 byte")
                .doesNotContain("Mario");
        assertThat(download("Mario Rossi").toString())
                .contains(ID.toString(), "content=11 byte")
                .doesNotContain("Mario");
    }

    private static AttachmentUpload upload(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        return new AttachmentUpload("elenco.txt", "text/plain", bytes.length, bytes);
    }

    private static AttachmentDownload download(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        return new AttachmentDownload(ID, "elenco.txt", "text/plain", bytes.length, bytes);
    }
}
