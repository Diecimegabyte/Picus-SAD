package picus.communications.domain;

/**
 * Tipo di destinatario di una comunicazione (ADR-010 §1, colonna {@code recipient_kind}).
 *
 * <p>Per un'OPT il destinatario è l'organizzazione: tutti gli account dell'OPT vedono la stessa riga.
 * Per un operatore pagato dal Banco è il suo account.
 */
public enum RecipientKind {
    OPT,
    OPERATORE
}
