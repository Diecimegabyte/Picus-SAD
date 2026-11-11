package it.unina.picus.providers.api;

import java.util.UUID;

/**
 * Vista di sola lettura di un erogatore. Non contiene dati identificativi di persone fisiche.
 *
 * @param id identificativo dell'erogatore
 * @param displayName nome con cui l'erogatore compare nell'elenco
 * @param type tipo di erogatore
 * @param municipality comune in cui opera
 */
public record ProviderView(UUID id, String displayName, ProviderType type, String municipality) {
}
