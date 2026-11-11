package it.unina.picus.catalog.api;

import java.util.UUID;

/**
 * Vista di sola lettura di una misura di sostegno del catalogo.
 *
 * @param id identificativo della misura
 * @param name nome della misura
 * @param description descrizione della misura
 */
public record MeasureView(UUID id, String name, String description) {
}
