package picus.communications.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Un destinatario di una comunicazione, fissato al momento dell'invio (snapshot, ADR-010 §1, ADR-007 §2).
 *
 * <p>Le righe si scrivono nella stessa transazione della comunicazione e sono l'unica fonte di
 * visibilità: un destinatario vede una comunicazione solo se ha la sua riga. Un'OPT registrata dopo
 * l'invio non vede quindi le comunicazioni passate, e una modifica successiva di un gruppo non cambia
 * chi doveva ricevere la comunicazione.
 *
 * <p>La riga porta anche la prima apertura ({@code openedAt}, {@code openedByAccountId}), che spegne
 * l'avviso di non letta. Si scrive solo con l'aggiornamento condizionale di
 * {@link CommunicationRecipientRepository#markOpened}, così resta la prima anche con richieste concorrenti.
 *
 * <p>La conferma di lettura di US-14 ({@code confirmedAt}, {@code confirmedByAccountId}) è la prova di lettura
 * che il Banco consulta: si scrive solo con {@link CommunicationRecipientRepository#markConfirmed}, con lo
 * stesso aggiornamento condizionale, e nessun caso d'uso la cancella o la modifica (ADR-010 §1, QS-09).
 */
@Entity
@Table(name = "communication_recipients",
        uniqueConstraints = @UniqueConstraint(name = "uk_communication_recipient",
                columnNames = {"communication_id", "recipient_kind", "recipient_id"}),
        indexes = @Index(name = "ix_communication_recipient_inbox", columnList = "recipient_kind, recipient_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CommunicationRecipient {

    @Id
    private UUID id;

    /** Nullo finché la riga non è salvata: Spring Data la riconcepisce come nuova e fa INSERT senza la SELECT di merge. */
    @Version
    private Long version;

    @Column(name = "communication_id", nullable = false, updatable = false)
    private UUID communicationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "recipient_kind", nullable = false, updatable = false, length = 20)
    private RecipientKind recipientKind;

    /** Identificativo dell'organizzazione (OPT) o dell'account (operatore). */
    @Column(name = "recipient_id", nullable = false, updatable = false)
    private UUID recipientId;

    /** Nome copiato all'invio; può essere sovrascritto solo in caso di anonimizzazione GDPR (art. 17.3.b). */
    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Column(name = "opened_at")
    private Instant openedAt;

    @Column(name = "opened_by_account_id")
    private UUID openedByAccountId;

    /** Prima conferma di lettura (US-14): data e ora della prova di lettura. */
    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    /** Account che ha confermato per primo; per un'OPT è l'operatore che ha premuto «Confermo la lettura». */
    @Column(name = "confirmed_by_account_id")
    private UUID confirmedByAccountId;

    /**
     * Crea la riga di un destinatario per una comunicazione appena inviata.
     *
     * @param communicationId comunicazione
     * @param recipientKind OPT o operatore
     * @param recipientId organizzazione o account
     * @param displayName nome del destinatario al momento dell'invio
     */
    public CommunicationRecipient(UUID communicationId, RecipientKind recipientKind, UUID recipientId, String displayName) {
        this.id = UUID.randomUUID();
        this.communicationId = Objects.requireNonNull(communicationId, "Comunicazione obbligatoria");
        this.recipientKind = Objects.requireNonNull(recipientKind, "Tipo di destinatario obbligatorio");
        this.recipientId = Objects.requireNonNull(recipientId, "Destinatario obbligatorio");
        this.displayName = displayName == null || displayName.isBlank() ? recipientId.toString() : displayName.trim();
    }

    /**
     * Dice se il destinatario ha già aperto la comunicazione.
     *
     * @return {@code true} dopo la prima apertura
     */
    public boolean isOpened() {
        return openedAt != null;
    }

    /**
     * Dice se il destinatario ha confermato la lettura (US-14).
     *
     * @return {@code true} dopo la prima conferma
     */
    public boolean isConfirmed() {
        return confirmedAt != null;
    }

    /**
     * Sostituisce il nominativo del destinatario con una dicitura anonima, preservando le prove
     * temporali di apertura e conferma di lettura (art. 17.3.b GDPR, ADR-007, #175).
     */
    public void anonymizeDisplayName() {
        this.displayName = "Account anonimizzato";
    }

    /**
     * Rimuove i riferimenti all'account che ha aperto o confermato la ricevuta, conservando
     * gli istanti istituzionali di apertura e conferma.
     */
    public void anonymizeAccount(UUID accountId) {
        Objects.requireNonNull(accountId, "Account obbligatorio");
        if (accountId.equals(openedByAccountId)) {
            openedByAccountId = null;
        }
        if (accountId.equals(confirmedByAccountId)) {
            confirmedByAccountId = null;
        }
        if (accountId.equals(recipientId) && recipientKind != RecipientKind.OPT) {
            anonymizeDisplayName();
        }
    }
}