package picus.requests.application;

import java.util.UUID;
import picus.requests.domain.RecipientType;

/** L'organizzazione viene dall'utente autenticato, mai dal form. */
public record SubmitRequestCommand(UUID measureId, RecipientType recipientType, String note) { }
