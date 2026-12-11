package picus.organizations.api;

import java.util.List;
import java.util.UUID;

/**
 * Contratto SPI per l'export (artt. 15 e 20 GDPR) e l'anonimizzazione selettiva (art. 17.3.b GDPR)
 * delle proposte di modifica anagrafica associate a un account (#175, US-34).
 */
public interface OptProposalPrivacyService {

    /** Restituisce tutte le proposte inviate dall'account indicato. */
    List<OptProposalPrivacyEntry> findProposalsByRequesterAccount(UUID accountId);

    /** Anonimizza lo username dell'autore sulle proposte inviate dall'account, preservando esito e date. */
    void anonymizeProposalsByRequesterAccount(UUID accountId);
}