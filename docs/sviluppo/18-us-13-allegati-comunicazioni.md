# US-13 — Allegati alle comunicazioni del Banco

Implementazione del 23/11/2026 per US-13 ([#17](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/17)), integrata nel modulo `communications` accanto a US-12 e US-24 secondo [ADR-007](../adr/ADR-007-comunicazione-e-tracciamento-lettura.md) e [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md) (§6).

## Vincoli e regole di dominio

- **Formati ammessi:** `PDF`, `DOCX`, `XLSX` (`AllowedAttachmentFormat`). La validazione verifica estensione, tipo MIME dichiarato (se presente) e firma binaria (*magic bytes*: `%PDF-` per PDF, intestazione ZIP `PK\x03\x04` per DOCX/XLSX) per bloccare file camuffati.
- **Dimensione massima:** **10 MB** per singolo file (`CommunicationAttachment.MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024`), allineata ai limiti Spring Boot `spring.servlet.multipart.max-file-size=10MB` e `max-request-size=50MB` in `application.yml`. File vuoti (0 byte) sono respinti.
- **Sicurezza nome file:** `CommunicationAttachment` rimuove prefissi di percorso (`/` e `\`) e rifiuta sequenze `..` o nomi vuoti.
- **Atomicità:** `CommunicationService.createCommunication` valida tutti gli allegati prima di salvare; se anche un solo file non è valido, né la comunicazione né gli altri allegati vengono persistiti.

## Rotte e autorizzazioni

| Operazione | Regola | Risultato |
| --- | --- | --- |
| `POST /banco/communications` (`multipart/form-data`) | Solo `OPERATORE_BANCO`, con CSRF | Salva comunicazione e allegati, poi redirect a `/banco/communications` |
| `GET /banco/communications/{id}/attachments/{attachmentId}` | Solo `OPERATORE_BANCO` | `200 OK` con `Content-Disposition: attachment` e `X-Content-Type-Options: nosniff` (`404` se assente o di altra comunicazione) |
| `GET /communications/{id}/attachments/{attachmentId}` | `OPERATORE_OPT` o `OPERATORE_PAGATO_DAL_BANCO` destinatari effettivi della comunicazione | `200 OK` con `Content-Disposition: attachment` e `X-Content-Type-Options: nosniff` (`404` se assente, estraneo o non destinatario) |
| Utente anonimo | Spring Security | Redirect a `/login` |

## Verifiche automatiche

- `CommunicationAttachmentTests`: validazione formati (estensione, MIME, magic bytes), limite esatto 10 MB, file vuoti, path traversal e copie difensive.
- `CommunicationAttachmentServiceTests`: salvataggio atomico di comunicazione e allegati multipli, rollback su file non valido, vincolo `communicationId` e matrice ruoli sul download.
- `JpaCommunicationAttachmentRepositoryTests`: persistenza reale su H2 (`@Lob`) e query singole/batch ordinate.
- `CommunicationAttachmentFlowTests`: invio multipart da `/banco/communications` con gruppo ed esclusioni, download HTTP per Banco e destinatario autorizzato, 404 uniforme per OPT non destinatarie, 403 per ruoli non abilitati e rifiuto di file non consentiti.