package picus.requests.application;

import java.util.UUID;

/**
 * Richiesta per cui si sta fissando l'appuntamento, con i soli dati che servono a riconoscerla (US-36). Niente OPT
 * richiedente né altri candidati, come nelle proposte ricevute.
 *
 * @param proposalId la proposta da accettare; {@code null} se la richiesta è già accettata e manca solo l'appuntamento
 */
public record AppointmentTarget(UUID requestId, UUID proposalId, String reference, String measureName,
                                String recipientLabel, String note, String providerName) {
}
