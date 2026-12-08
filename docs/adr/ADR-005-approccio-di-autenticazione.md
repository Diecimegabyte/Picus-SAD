# ADR-005: Approccio di autenticazione

> **Versione 1.0 del 20/11/2026** · Stato: **Accettato** · Fonti: slide ADD della docente (Initial technology baseline, role-based access control), [US-02 e US-03](../requirements/04-product-backlog.md), [QS-01](../quality-scenarios/QS-01-isolamento-dati.md), [QS-02](../quality-scenarios/QS-02-gestione-account.md). Validata e accettata all'unanimità nella Sprint Review S2 del 20/11/2026 ([verbale](../reviews/S2-registro-review.md)).

> **Revisione del 14 novembre 2026 (v0.4):** con US-02 gli utenti di prova passano dalla memoria al database (entità `UserAccount`, password salvata come hash). Si accede con lo username o con l'email. `IdentityQueryService.currentUser()` senza utente autenticato lancia `AuthenticationCredentialsNotFoundException`. I nomi dei ruoli in codice sono quelli di `UserRole`. Aggiunte la regola della password, il cambio obbligatorio al primo accesso, il reset via email e una pagina di login nostra (decisioni del PO del 14/11). Proposta, da validare con il gruppo.

> **Revisione del 13 novembre 2026 (v0.3):** Spring Security entra nella base tecnica (decisione del PO del 13/11, da validare con il gruppo). Il filtro per organizzazione è imposto dai repository del dominio (K6, [01-driver-architetturali.md](../architecture/01-driver-architetturali.md) §8). Aggiunte due alternative. Utenti di prova in memoria fino a US-02. Le sigle K*n* sono le decisioni descritte in [01-driver-architetturali.md §8](../architecture/01-driver-architetturali.md).

## Contesto

Gli utenti hanno quattro ruoli: Operatore Banco, Operatore OPT, Operatore pagato dal Banco, Amministratore Account (US-03). Il driver "Different user roles" richiede autenticazione e autorizzazione per ruolo. Ogni OPT deve vedere solo i propri dati (QS-01). Le slide indicano Spring Security (**Fonte**). Nell'MVP esiste solo il login (US-02); cambio password e recupero credenziali arrivano dopo. Gli account sono dati di prova.

## Decisione

**Proposta.**

* Autenticazione con Spring Security: login con credenziali (username o email e password), password memorizzate con hash, sessione gestita dal framework.
* Autorizzazione basata sui ruoli per le pagine e le funzioni (quattro ruoli).
* Il filtro per organizzazione è imposto per costruzione dalle interfacce di repository del dominio (decisione del PO del 13/11, da validare con il gruppo). Per i dati delle OPT i repository espongono solo metodi che ricevono `organizationId` (ad esempio `findByIdAndOrganizationId`). I metodi per gli operatori del Banco sono separati, hanno nomi espliciti e sono protetti per ruolo.
* Il livello `application` ricava l'organizzazione dall'utente autenticato fornito da `identity.api`, perché il solo controllo per ruolo non impedisce a un'OPT di leggere le pratiche di un'altra.
* Gli account sono nel database, con la password salvata come hash (US-02). Per la demo locale `DemoUsersInitializer` crea un utente per ruolo più una seconda OPT, con la password in configurazione e senza profilo Spring.
* **Cambio password al primo accesso** (US-02, criterio 2): un account nuovo ha l'obbligo di cambiare la password. Finché non lo fa, ogni pagina rimanda a `/account/password`. Dopo il cambio si rientra con la nuova password. Gli utenti di prova partono senza obbligo, perché il database in memoria si ricrea a ogni avvio.
* **Regola della password** (decisione del PO del 14/11): si seguono le indicazioni di NIST SP 800-63B-4, §3.1.1.2 (password verifiers), con **una deviazione dichiarata sulla lunghezza minima**:
  * da 12 a 64 caratteri, contati come code point Unicode. NIST chiede almeno 15 caratteri per le password usate come unico fattore, come in PICUS: scegliamo 12 per comodità degli operatori, accettando una protezione minore;
  * nessuna regola di composizione (maiuscole, numeri, simboli obbligatori), come chiede NIST;
  * la nuova password deve essere diversa dalla precedente. Nessuna scadenza periodica;
  * al massimo 72 byte in UTF-8, perché BCrypt considera solo i primi 72 byte;
  * il confronto con una lista di password comuni (blocklist), previsto da NIST, è rimandato ad AB-14.
* **Reset della password via email** (US-02, criterio 3, decisioni del PO del 14/11):
  * dalla pagina di login ("Password dimenticata?") l'utente inserisce email o username. La risposta è sempre la stessa, così non rivela quali account esistono;
  * il link contiene un token casuale di 32 byte (`SecureRandom`). Nel database si salva solo il suo hash SHA-256. Il link vale **30 minuti e una sola volta**. Un nuovo link annulla quelli precedenti dello stesso account, e un reset riuscito li annulla tutti;
  * il link si costruisce dalla proprietà `picus.base-url`, mai dall'header `Host` della richiesta, per evitare che un attaccante faccia arrivare un link verso un altro sito (*host header injection*);
  * l'invio usa `spring-boot-starter-mail`. Senza SMTP il recapito viene saltato. Il profilo locale `demo` offre una casella di test riservata all'Amministratore Account su `/demo/mail`;
  * **rapporto con K9** ([01-driver-architetturali.md](../architecture/01-driver-architetturali.md) §8): nell'MVP l'email era riservata al recupero delle credenziali; dal 06/12/2026 con US-30 ([#192](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/192), [ADR-007](ADR-007-comunicazione-e-tracciamento-lettura.md)) lo stesso adattatore SMTP invia anche avvisi facoltativi dopo il commit per nuove proposte e comunicazioni (solo riferimento e link, mentre contenuti e prova di lettura restano interni alla Web App).
* **Secondo fattore TOTP** (US-32): gli account Banco e Amministratore non demo devono completare una verifica TOTP dopo la password; al primo accesso registrano un segreto tramite QR e confermano il codice. L'autenticazione con la sola password resta limitata all'iscrizione/verifica MFA e non persiste le autorità operative. Se è richiesto anche il cambio password iniziale, l'ordine è iscrizione/verifica MFA, visualizzazione dei codici di recupero, cambio password obbligatorio (che termina la sessione) e nuovo accesso con la nuova password e TOTP, prima dell'area operativa. Il segreto è cifrato con `SensitiveStringConverter` (AES-GCM), i codici di recupero sono salvati come hash, mostrati una sola volta e consumati individualmente. Cinque codici errati bloccano temporaneamente le verifiche per 15 minuti. OPT e Operatori pagati dal Banco possono attivarlo dal menu account. Gli account demo sono esplicitamente marcati e non richiedono MFA.
* **Azzeramento e riattivazione MFA**: l'Amministratore può azzerare il fattore di un altro account; l'operazione è registrata nell'audit. L'azzeramento richiede una nuova registrazione e genera un codice di autorizzazione casuale monouso, mostrato una sola volta all'Amministratore perché lo consegni all'utente attraverso un canale separato. Il codice non è la password né un codice di recupero e viene verificato e consumato prima che l'utente possa associare il nuovo fattore.
* La pagina di login è nostra (`templates/identity/login.html`), perché quella predefinita di Spring Security non permette di aggiungere il link di reset. L'autenticazione resta a Spring Security.
* Il modulo `identity` possiede utenti, ruoli e credenziali. Gli altri moduli ricevono l'utente corrente tramite `identity.api`, senza leggere la sua tabella.
* Il canale è HTTPS (vedi la [deployment view](../architecture/05-deployment-view.md)).

## Alternative considerate

| Alternativa | Perché non è stata scelta |
| --- | --- |
| Lunghezza minima di 15 caratteri, come NIST SP 800-63B-4 | Scartata dal PO il 14/11: 12 caratteri sono più comodi per gli operatori. Da rivalutare se si introduce un secondo fattore o se il committente chiede la piena conformità |
| Regole di composizione (maiuscola, numero, simbolo) | NIST SP 800-63B-4 le sconsiglia: rendono le password più difficili da ricordare senza aumentare davvero la sicurezza |
| Autenticazione costruita a mano | Rischio di errori di sicurezza e lavoro inutile. Spring Security è nella baseline |
| Provider di identità esterno (OAuth2, SPID) | Il committente non lo chiede per gli utenti. Per ora non ci sono utenti esterni da federare. Da rivalutare se emergono requisiti (il portale ministeriale usa probabilmente SPID, ma è un sistema esterno, OQ-15) |
| Solo controllo per ruolo, senza filtro per organizzazione | Non soddisfa QS-01 |
| Filtro Hibernate o Row Level Security di PostgreSQL | Non scelto: la RLS non esiste su H2, quindi dev e test divergerebbero dalla produzione. Inoltre lega il controllo al DBMS |
| Controllo esplicito in ogni caso d'uso | Non scelto: basta un controllo dimenticato per esporre i dati di un'altra OPT |
| Autenticazione biometrica | Opzione facoltativa non prioritaria, citata in US-02 |

## Conseguenze

* Il login e i ruoli si costruiscono su un framework noto. La dipendenza Spring Security è nella base tecnica dal 13/11. Con US-02 e US-03 gli utenti di prova lasciano il posto agli account a database (vedi "Tempi di introduzione").
* Il controllo per organizzazione è codice nostro e va coperto dalla matrice di test di QS-01.
* Le regole di autorizzazione dettagliate (matrice ruolo-funzione) e il perimetro dell'audit sono nell'[architecture backlog](../architecture/07-architecture-backlog.md) (AB-01, AB-02).
* I nomi dei ruoli in codice sono quelli di `identity.api.UserRole`. Non è decisa la durata della sessione.
* Gli operatori di tipo 3 non hanno account (OQ-01): non sono utenti di questo meccanismo.

## Tempi di introduzione

**Proposta**, decisione del PO del 13/11 che supera quella dell'11/11 (da validare con il gruppo). Spring Security entra nella base tecnica dello skeleton (K3). Fino a US-02 gli utenti di prova erano in memoria. Dal 14/11 (US-02) sono account a database, creati per la demo locale da `DemoUsersInitializer`. Lo skeleton usa un'OPT fissa, come specificato in [06-walkthrough-mvp-e-walking-skeleton.md](../architecture/06-walkthrough-mvp-e-walking-skeleton.md), e ogni pagina richiede il login.
