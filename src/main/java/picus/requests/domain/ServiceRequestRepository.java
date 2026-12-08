package picus.requests.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** K6: letture OPT sempre con organizationId; consultazioni Banco esplicite e separate. */
public interface ServiceRequestRepository {
    ServiceRequest save(ServiceRequest request);
    Optional<ServiceRequest> findByIdAndOrganizationId(UUID id, UUID organizationId);
    List<ServiceRequest> findByOrganizationId(UUID organizationId);
    Optional<ServiceRequest> findByIdForBanco(UUID id);
    /** Ordine FIFO: createdAt, poi UUID nel medesimo ordine del database. */
    List<ServiceRequest> findAllForBanco();
    /** Pratiche Inviate e In lavorazione, in ordine FIFO: la parte dell'elenco Banco che va mostrata tutta. */
    List<ServiceRequest> findOpenForBanco();
    /** Una pagina (da 0) delle pratiche nello stato indicato, dalla più nuova: createdAt, poi id, decrescenti. */
    List<ServiceRequest> findLatestForBanco(RequestStatus status, int page, int size);
    /** Numero di pratiche nello stato indicato, senza leggerle. */
    long countByStatusForBanco(RequestStatus status);
    /** Numero di pratiche con una proposta aperta verso uno degli erogatori indicati: contatore del menu. */
    long countWithOpenProposalTo(Collection<UUID> providerIds);
    /** Identificativo della prima pratica Inviata, senza lock: lettura per il dettaglio Banco. */
    Optional<UUID> findOldestSubmittedIdForBanco();
    /** Prima pratica Inviata, bloccata fino al termine della transazione Banco. */
    Optional<ServiceRequest> findOldestSubmittedForBanco();
    /** Pratica con almeno una proposta verso uno degli erogatori indicati: letture del candidato che risponde. */
    Optional<ServiceRequest> findByIdWithProposalsOf(UUID id, Collection<UUID> providerIds);
    /** Pratiche con una proposta aperta verso uno degli erogatori indicati. */
    List<ServiceRequest> findWithOpenProposalTo(Collection<UUID> providerIds);
    /** Pratiche con una proposta accettata da uno degli erogatori indicati: viste «assegnate» del candidato. */
    List<ServiceRequest> findWithAcceptedProposalTo(Collection<UUID> providerIds);
    /** Pratiche accettate dell'organizzazione richiedente, con l'appuntamento già letto: agenda dell'OPT (US-39). */
    List<ServiceRequest> findAcceptedOfOrganizationWithAppointment(UUID organizationId);
    /** Pratiche accettate da uno degli erogatori indicati, con l'appuntamento già letto: agenda del candidato (US-39). */
    List<ServiceRequest> findAcceptedByProvidersWithAppointment(Collection<UUID> providerIds);
    /** Pratiche accettate ancora senza appuntamento, dalla prima accettata: le fissa il Banco (US-42). */
    List<ServiceRequest> findAcceptedWithoutAppointmentForBanco();
    /** Quante pratiche accettate aspettano l'appuntamento, senza leggerle: contatore del menu Banco (US-42). */
    long countAcceptedWithoutAppointmentForBanco();
    /**
     * Conta le proposte ACCEPTED per ciascun erogatore nella lista fornita.
     * Il risultato contiene solo gli identificativi che hanno almeno un'accettazione.
     * Usato per il sub-ordinamento per carico (US-08b, #12).
     */
    Map<UUID, Long> countAcceptedProposalsByProviderId(Collection<UUID> providerIds);
    /**
     * Carico di ciascun erogatore con una sola query (US-31): proposte accettate con esito in {@code [from, to)}
     * e proposte in attesa. Assenti gli erogatori senza nessuna delle due.
     */
    Map<UUID, ProviderLoad> loadByProviderId(Collection<UUID> providerIds, Instant from, Instant to);
    /** Richieste create nel periodo {@code [from, to)} per organizzazione; assenti le organizzazioni senza richieste. */
    Map<UUID, Long> countCreatedByOrganization(Instant from, Instant to);
    /** Richieste accettate con esito nel periodo {@code [from, to)} per organizzazione. */
    Map<UUID, Long> countAcceptedByOrganization(Instant from, Instant to);
    /** Numero di pratiche Inviate, senza leggerle: contatore del menu Banco. */
    long countSubmittedForBanco();
    /** Proposte con uno degli esiti indicati, dalla più recente: pagina {@code page} (da 0) di {@code size}. Storico del Banco. */
    ResolvedProposalPage findResolvedProposalsForBanco(Collection<ProposalStatus> outcomes, int page, int size);
    /** Come {@link #findResolvedProposalsForBanco}, solo verso gli erogatori indicati: storico del candidato. */
    ResolvedProposalPage findResolvedProposalsTo(Collection<UUID> providerIds, Collection<ProposalStatus> outcomes, int page, int size);
}
