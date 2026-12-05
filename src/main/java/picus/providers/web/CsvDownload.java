package picus.providers.web;

import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Risposta HTTP di un CSV da scaricare, con le stesse intestazioni del riepilogo trimestrale (US-17, US-33). */
final class CsvDownload {

    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private CsvDownload() {
    }

    static ResponseEntity<byte[]> of(String fileName, byte[] body) {
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
            .header("X-Content-Type-Options", "nosniff")
            .contentType(CSV)
            .body(body);
    }
}
