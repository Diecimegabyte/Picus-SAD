package picus.providers.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Persistenza dell'offerta, posseduta da providers; gli altri moduli usano soltanto providers.api. */
public interface ProviderRepository {
    Optional<Provider> findById(UUID id);
    Optional<Provider> findByOperatorAccountId(UUID operatorAccountId);
    List<Provider> findOffering(UUID measureId);
    boolean existsById(UUID id);
    Provider save(Provider provider);
}
