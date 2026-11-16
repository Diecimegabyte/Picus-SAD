package picus.organizations.api;

import java.util.UUID;

/**
 * Contratto di scrittura del modulo {@code organizations} per la gestione manuale degli account (US-01).
 *
 * <p>Lo usa il modulo {@code identity} per creare l'anagrafica di una OPT insieme al suo account.
 * Solo l'Amministratore Account può chiamarlo (US-01, criterio 5; QS-02). I dati passano come
 * parametri, non come record: sono dati dell'organizzazione, non degli assistiti (QS-03).
 */
public interface OrganizationAdministrationService {

    /**
     * Registra l'anagrafica di una nuova OPT.
     *
     * @param name ragione sociale
     * @param municipality comune
     * @param address indirizzo
     * @param taxCode codice fiscale
     * @param contactPerson referente
     * @return identificativo della nuova organizzazione
     * @throws IllegalArgumentException se un dato obbligatorio manca
     * @throws org.springframework.security.access.AccessDeniedException se chi chiama non è Amministratore Account
     */
    UUID registerOpt(String name, String municipality, String address, String taxCode, String contactPerson);
}
