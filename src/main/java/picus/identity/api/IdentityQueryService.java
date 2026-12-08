package picus.identity.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contratto del modulo {@code identity}: consultazione dell'utente corrente e degli operatori.
 *
 * <p>Implementato dal livello {@code application} di {@code identity}. Lo usano {@code requests},
 * {@code providers} e {@code catalog} per l'utente corrente, {@code communications} (US-24) per
 * l'elenco degli operatori pagati dal Banco e {@code reporting} (US-15, US-16)
 * ({@code docs/architecture/09-api-dei-moduli.md} §3.1).
 */
public interface IdentityQueryService {

    /**
     * Restituisce l'utente autenticato per la richiesta corrente, con ruolo e organizzazione.
     *
     * <p>Non restituisce mai {@code null}. Senza utente autenticato lancia
     * {@code AuthenticationCredentialsNotFoundException} di Spring Security.
     *
     * @return l'utente corrente
     */
    CurrentUser currentUser();

    /**
     * Restituisce nome e tipologia dell'operatore pagato dal Banco attualmente autenticato (US-15),
     * senza esporre email o telefono (QS-04).
     *
     * <p>Restituisce {@link Optional#empty()} se l'utente autenticato ha un ruolo diverso da
     * {@link UserRole#OPERATORE_PAGATO_DAL_BANCO}.
     *
     * @return vista essenziale dell'operatore corrente, o vuoto se ha un altro ruolo
     * @throws org.springframework.security.authentication.AuthenticationCredentialsNotFoundException
     *         se nessun utente è autenticato
     */
    Optional<OperatorAccountView> currentOperator();

    /**
     * Restituisce gli account attivi con ruolo Operatore pagato dal Banco, ordinati per username (US-24).
     *
     * <p>Gli account revocati sono esclusi. Il nome mostrato e la tipologia vengono dal profilo
     * dell'operatore; senza profilo valgono lo username e la tipologia «Interno». Nessun dato
     * contrattuale o di contatto esce da questo metodo: i contatti escono solo da
     * {@link #findOperatorContact(UUID)}, per la scheda operatore del Banco (US-06, QS-04).
     *
     * @return elenco degli operatori attivi, lista vuota se nessuno presente
     */
    List<OperatorAccountView> findActiveOperators();

    /**
     * Restituisce nome, tipologia, email e telefono di un Operatore pagato dal Banco (US-06).
     *
     * <p>Vuoto se l'identificativo è nullo, se l'account non esiste o se ha un altro ruolo. Senza profilo
     * valgono lo username come nome, la tipologia «Interno» e nessun telefono. Solo l'Operatore del Banco
     * può leggere i contatti (QS-04).
     *
     * @param accountId identificativo dell'account dell'operatore
     * @return i contatti, o vuoto
     * @throws org.springframework.security.access.AccessDeniedException se l'utente corrente non è del Banco
     */
    Optional<OperatorContactView> findOperatorContact(UUID accountId);

    /**
     * Blocca l'account fino alla fine della transazione del chiamante e dice se è ancora attivo, cioè non revocato
     * né anonimizzato (#175). Serve a chi sta per scrivere un dato personale indirizzato all'account, per esempio
     * una notifica di {@code requests} (US-42): finché la transazione è aperta revoca e anonimizzazione dello stesso
     * account aspettano, quindi o trovano il dato già salvato e lo puliscono, oppure il chiamante legge l'account già
     * revocato e non scrive niente.
     *
     * <p>Richiede una transazione già aperta: senza, il blocco finirebbe subito e non proteggerebbe niente.
     *
     * @param accountId identificativo dell'account; {@code null} vale come assente
     * @return {@code true} solo per un account esistente e attivo
     * @throws org.springframework.transaction.IllegalTransactionStateException senza transazione in corso
     */
    boolean lockIfActive(UUID accountId);
}
