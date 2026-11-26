package picus.requests.application;

import java.time.Instant;

/**
 * Richiesta accettata da un erogatore che l'utente risponde. Dati minimi: niente OPT richiedente,
 * altri candidati o storico.
 */
public record AssignedRequestView(String measureName, String recipientLabel, String note, String providerName,
                                  Instant acceptedAt) { }
