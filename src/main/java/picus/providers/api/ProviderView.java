package picus.providers.api;

import java.util.UUID;

/**
 * Vista di sola lettura di un erogatore. Nessun contatto (telefono, email): per gli operatori, però,
 * {@code displayName} è il nome e cognome di una persona, quindi la vista va mostrata solo a chi può vederlo.
 *
 * @param id identificativo dell'erogatore
 * @param displayName nome con cui l'erogatore compare nell'elenco
 * @param type tipo di erogatore
 * @param municipality comune in cui opera
 * @param organizationId OPT che risponde per l'erogatore, {@code null} se non è un'OPT erogatrice collegata
 * @param accountUserId utente che risponde per l'erogatore, {@code null} se non è un operatore collegato
 * @param proximityRank prossimità rispetto all'OPT richiedente: 0 = stesso comune, 1 = comune confinante,
 *                      2 = altro comune o sconosciuto (valore di default quando non calcolato)
 * @param nearestMunicipality comune che ha dato {@code proximityRank}: per un operatore può essere uno dei comuni
 *                            coperti invece della sede ({@code municipality}); senza OPT richiedente è la sede
 */
public record ProviderView(UUID id, String displayName, ProviderType type, String municipality,
        UUID organizationId, UUID accountUserId, int proximityRank, String nearestMunicipality) {

    /** Vista senza riferimento di vicinanza: il comune più vicino è la sede. */
    public ProviderView(UUID id, String displayName, ProviderType type, String municipality,
            UUID organizationId, UUID accountUserId, int proximityRank) {
        this(id, displayName, type, municipality, organizationId, accountUserId, proximityRank, municipality);
    }
}
