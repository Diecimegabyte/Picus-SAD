package picus.communications.application;

import java.time.Instant;
import picus.communications.domain.RecipientKind;

/**
 * Una riga del registro di lettura di una comunicazione, come la vede il Banco (US-14).
 *
 * @param kind OPT o operatore
 * @param displayName nome del destinatario copiato all'invio
 * @param openedAt prima apertura, {@code null} se non ancora aperta
 * @param confirmedAt prima conferma di lettura, {@code null} se non ancora confermata
 */
public record ReadReceiptView(RecipientKind kind, String displayName, Instant openedAt, Instant confirmedAt) {

    /**
     * Dice se il destinatario ha confermato la lettura.
     *
     * @return {@code true} con una conferma registrata
     */
    public boolean confirmed() {
        return confirmedAt != null;
    }
}
