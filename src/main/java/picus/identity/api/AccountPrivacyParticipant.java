package picus.identity.api;

import java.util.UUID;

/**
 * Contratto SPI implementato dai moduli di dominio per partecipare all'export (artt. 15, 20 GDPR)
 * e all'anonimizzazione selettiva (art. 17.3.b GDPR) dei dati personali riferiti a un account (#175).
 */
public interface AccountPrivacyParticipant {

    /**
     * Estrae i dati personali associati all'account nel perimetro del modulo.
     *
     * @param accountId identificativo dell'account interessato
     * @param organizationId organizzazione dell'account (valorizzata solo per {@code OPERATORE_OPT}, altrimenti {@code null})
     * @return sezione esportabile (può avere {@code entries} vuoto se non ci sono dati nel modulo)
     */
    AccountDataSection exportAccountData(UUID accountId, UUID organizationId);

    /**
     * Esegue l'anonimizzazione o la cancellazione selettiva dei dati personali dell'account nel modulo,
     * preservando gli aggregati e le ricevute istituzionali richiesti dall'art. 17.3.b GDPR.
     *
     * @param accountId identificativo dell'account da anonimizzare
     */
    void anonymizeAccountData(UUID accountId);

    /**
     * Anonimizza i dati personali dell'account nell'ambito della retention automatica.
     * I moduli con scadenze autonome possono sovrascrivere questo comportamento e applicare
     * la propria soglia in un servizio di retention dedicato.
     */
    default void anonymizeAccountDataForRetention(UUID accountId) {
        anonymizeAccountData(accountId);
    }
}