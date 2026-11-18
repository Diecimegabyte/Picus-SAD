package picus.requests.application;

import picus.providers.api.ProviderType;

/** Solo l'erogatore finale, senza identificativi interni o storico dei candidati. */
public record AcceptedProviderView(String displayName, ProviderType type, String municipality) { }
