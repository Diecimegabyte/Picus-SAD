package picus.communications.application;

import picus.communications.domain.AudienceType;
import picus.communications.domain.CommunicationCategory;

import java.util.Set;
import java.util.UUID;

/**
 * Dati di un invio del Banco (US-12a, US-24 AC 3).
 *
 * @param title oggetto
 * @param content testo
 * @param audience a chi mandarla (ADR-010 §2)
 * @param groupId gruppo scelto, solo se {@code audience} è {@link AudienceType#GRUPPO}
 * @param excludedIds destinatari da togliere da questo invio, anche vuoto
 * @param category tipologia della comunicazione
 * @param authorAccountId account del Banco che la invia
 */
public record CreateCommunicationCommand(
        String title,
        String content,
        AudienceType audience,
        UUID groupId,
        Set<UUID> excludedIds,
        CommunicationCategory category,
        UUID authorAccountId
) {}
