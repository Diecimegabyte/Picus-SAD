package picus.communications.application;

import picus.communications.domain.CommunicationCategory;
import picus.communications.domain.RecipientGroupType;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Comunicazione come la mostrano le pagine del Banco e dei destinatari.
 *
 * @param id identificativo
 * @param title oggetto
 * @param content testo
 * @param recipientGroup come è salvato chi la riceve
 * @param targetOrganizationIds OPT selezionate, vuoto se non selezionate
 * @param audienceLabel a chi è andata, per esempio «Gruppo «Parrocchie», tranne 1»
 * @param category tipologia
 * @param createdAt data di invio
 */
public record CommunicationSummaryView(
        UUID id,
        String title,
        String content,
        RecipientGroupType recipientGroup,
        Set<UUID> targetOrganizationIds,
        String audienceLabel,
        CommunicationCategory category,
        Instant createdAt
) {}
