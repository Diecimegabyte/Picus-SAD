package picus.communications.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.api.CommunicationInboxQueryService;
import picus.communications.domain.Communication;
import picus.communications.domain.CommunicationAttachment;
import picus.communications.domain.CommunicationAttachmentRepository;
import picus.communications.domain.CommunicationRecipient;
import picus.communications.domain.CommunicationRecipientRepository;
import picus.communications.domain.CommunicationRepository;

/**
 * Area comunicazioni dei destinatari: elenco, dettaglio, apertura, conferma di lettura e conteggio delle non
 * lette (US-12b, US-12c, US-14, ADR-010 §1, §4, §5, §7).
 *
 * <p>Ogni metodo parte dall'utente autenticato tramite {@link CommunicationAccessPolicy}: un destinatario vede
 * solo le comunicazioni con la sua riga. Una comunicazione assente o di altri dà sempre lo stesso risultato
 * vuoto, che il controller trasforma in 404 uniforme.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommunicationInboxService implements CommunicationInboxQueryService {

    /** Il Banco firma le comunicazioni come istituzione: l'account del singolo operatore resta interno. */
    static final String SENDER = "Banco, Centro Operativo Regionale";
    private static final int EXCERPT_LENGTH = 140;

    private final CommunicationAccessPolicy accessPolicy;
    private final CommunicationRecipientRepository recipients;
    private final CommunicationRepository communications;
    private final CommunicationAttachmentRepository attachments;
    private final Clock clock;

    /**
     * Le comunicazioni ricevute dall'utente corrente, dalla più recente.
     *
     * @return elenco dell'area; vuoto per i ruoli senza area comunicazioni
     */
    @Transactional(readOnly = true)
    public List<InboxItemView> inbox() {
        Optional<CommunicationAccessPolicy.RecipientKey> key = accessPolicy.currentRecipient();
        if (key.isEmpty()) {
            return List.of();
        }
        Map<UUID, CommunicationRecipient> rows = recipients
            .findByRecipientKindAndRecipientId(key.get().kind(), key.get().id()).stream()
            .collect(Collectors.toMap(CommunicationRecipient::getCommunicationId, Function.identity(), (a, b) -> a));
        Collection<UUID> ids = rows.keySet();
        Map<UUID, Long> attachmentCounts = ids.isEmpty() ? Map.of()
            : attachments.findByCommunicationIdInOrderByUploadedAtAscIdAsc(ids).stream()
                .collect(Collectors.groupingBy(CommunicationAttachment::getCommunicationId, Collectors.counting()));
        return communications.findAllByIds(ids).stream()
            .sorted(Comparator.comparing(Communication::getCreatedAt).reversed())
            .map(c -> new InboxItemView(c.getId(), c.getTitle(), excerpt(c.getContent()), c.getCategory(),
                c.getCreatedAt(), rows.get(c.getId()).isOpened(), rows.get(c.getId()).isConfirmed(), attachmentCounts.getOrDefault(c.getId(), 0L).intValue()))
            .toList();
    }

    /**
     * Dettaglio di una comunicazione dell'utente corrente. Di sola lettura: non registra l'apertura
     * (ADR-010 §7: un GET può partire senza che la persona abbia letto, per esempio con il precaricamento).
     *
     * @param communicationId comunicazione
     * @return il dettaglio, oppure vuoto se la comunicazione non esiste o non è dell'utente
     */
    @Transactional(readOnly = true)
    public Optional<InboxDetailView> detail(UUID communicationId) {
        return accessPolicy.recipientRow(communicationId).flatMap(row ->
            communications.findById(communicationId).map(c -> new InboxDetailView(
                c.getId(), c.getTitle(), c.getContent(), SENDER, c.getCategory(), c.getCreatedAt(), row.getOpenedAt(),
                row.getConfirmedAt(),
                attachments.findByCommunicationIdOrderByUploadedAtAscIdAsc(c.getId()).stream()
                    .map(a -> new AttachmentMetadata(a.getId(), a.getCommunicationId(), a.getFileName(),
                        a.getContentType(), a.getSizeBytes(), a.getUploadedAt()))
                    .toList())));
    }

    /**
     * Registra la prima apertura dell'utente corrente (ADR-010 §1, §7). Una seconda apertura, o una richiesta
     * concorrente, non cambia data e account della prima: l'aggiornamento è condizionale e atomico.
     *
     * @param communicationId comunicazione
     * @return {@code true} se la comunicazione è dell'utente, aperta adesso o prima; {@code false} se non è sua
     */
    @Transactional
    public boolean open(UUID communicationId) {
        Optional<CommunicationAccessPolicy.RecipientKey> key = accessPolicy.currentRecipient();
        Optional<CommunicationRecipient> row = accessPolicy.recipientRow(communicationId);
        if (key.isEmpty() || row.isEmpty()) {
            return false;
        }
        int updated = recipients.markOpened(row.get().getId(), Instant.now(clock), key.get().accountId());
        if (updated == 1) {
            log.info("Comunicazione {} aperta per la prima volta da {} {}", communicationId, key.get().kind(), key.get().id());
        }
        return true;
    }

    /**
     * Registra la prima conferma di lettura dell'utente corrente (US-14, ADR-010 §1). Se l'apertura manca, la
     * registra insieme. Un secondo POST, o uno concorrente, non cambia data e account della prima conferma: gli
     * aggiornamenti sono condizionali e atomici, e la riga viene riletta per restituire la ricevuta esistente.
     *
     * @param communicationId comunicazione
     * @return data e ora della conferma registrata (adesso o prima); vuoto se la comunicazione non è dell'utente
     */
    @Transactional
    public Optional<Instant> confirm(UUID communicationId) {
        Optional<CommunicationAccessPolicy.RecipientKey> key = accessPolicy.currentRecipient();
        Optional<CommunicationRecipient> row = accessPolicy.recipientRow(communicationId);
        if (key.isEmpty() || row.isEmpty()) {
            return Optional.empty();
        }
        UUID rowId = row.get().getId();
        Instant now = Instant.now(clock);
        recipients.markOpened(rowId, now, key.get().accountId());
        if (recipients.markConfirmed(rowId, now, key.get().accountId()) == 1) {
            log.info("Lettura della comunicazione {} confermata da {} {} (account {})",
                communicationId, key.get().kind(), key.get().id(), key.get().accountId());
        }
        return recipients.findById(rowId).map(CommunicationRecipient::getConfirmedAt);
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnreadForCurrentUser() {
        return accessPolicy.currentRecipient()
            .map(key -> recipients.countByRecipientKindAndRecipientIdAndOpenedAtIsNull(key.kind(), key.id()))
            .orElse(0L);
    }

    private static String excerpt(String content) {
        String oneLine = content == null ? "" : content.replaceAll("\\s+", " ").trim();
        return oneLine.length() <= EXCERPT_LENGTH ? oneLine : oneLine.substring(0, EXCERPT_LENGTH).trim() + "…";
    }
}
