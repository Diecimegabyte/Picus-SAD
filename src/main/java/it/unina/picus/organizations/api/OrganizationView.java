package it.unina.picus.organizations.api;

import java.util.UUID;

/**
 * Vista di sola lettura di un'organizzazione (Banco o OPT).
 *
 * @param id identificativo dell'organizzazione
 * @param name nome dell'organizzazione
 * @param municipality comune di riferimento
 * @param type tipo di organizzazione
 */
public record OrganizationView(UUID id, String name, String municipality, OrganizationType type) {
}
