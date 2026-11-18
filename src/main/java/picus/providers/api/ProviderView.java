package picus.providers.api;

import java.util.UUID;

/**
 * Vista di sola lettura di un erogatore. Non contiene dati identificativi di persone fisiche.
 *
 * @param id identificativo dell'erogatore
 * @param displayName nome con cui l'erogatore compare nell'elenco
 * @param type tipo di erogatore
 * @param municipality comune in cui opera
 * @param organizationId OPT che risponde per l'erogatore, {@code null} se non è un'OPT erogatrice collegata
 * @param accountUserId utente che risponde per l'erogatore, {@code null} se non è un operatore collegato
 */
public record ProviderView(UUID id, String displayName, ProviderType type, String municipality,
        UUID organizationId, UUID accountUserId) {
}
