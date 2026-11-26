package picus.providers.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Persistenza dell'offerta, posseduta da providers; gli altri moduli usano soltanto providers.api. */
public interface ProviderRepository {
    Optional<Provider> findById(UUID id);

    /**
     * Cerca più erogatori in una sola lettura.
     *
     * @param ids identificativi
     * @return gli erogatori trovati
     */
    List<Provider> findAllById(Iterable<UUID> ids);
    List<Provider> findOffering(UUID measureId);
    List<Provider> findByOrganizationId(UUID organizationId);

    /**
     * Profili di più organizzazioni in una sola query.
     *
     * @param organizationIds identificativi delle organizzazioni
     * @return i profili trovati
     */
    List<Provider> findByOrganizationIdIn(Collection<UUID> organizationIds);
    List<Provider> findByAccountUserId(UUID accountUserId);
    boolean existsById(UUID id);
    Provider save(Provider provider);
}
