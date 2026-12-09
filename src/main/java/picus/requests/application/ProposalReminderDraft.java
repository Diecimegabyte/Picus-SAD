package picus.requests.application;

import java.util.UUID;

/**
 * Promemoria da precompilare nel form delle comunicazioni (US-29). Il Banco lo rilegge e lo invia: da qui non parte
 * nulla. Contiene solo numero della pratica, misura e link, mai dati dell'assistito né la nota (QS-03).
 *
 * @param audience scelta dei destinatari nel form: {@code OPT_SCELTE} per un'OPT, {@code OPERATORI_SCELTI} per un operatore
 * @param recipientId OPT o account operatore che risponde per il candidato
 * @param title oggetto proposto
 * @param content testo proposto
 */
public record ProposalReminderDraft(String audience, UUID recipientId, String title, String content) { }
