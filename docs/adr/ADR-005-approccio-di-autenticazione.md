# ADR-005: Approccio di autenticazione

> **Versione 0.4 del 14/11/2026** · Stato: **Proposto** (bozza da validare con il gruppo) · Fonti: slide ADD della docente (Initial technology baseline, role-based access control), [US-02 e US-03](../requirements/04-product-backlog.md), [QS-01](../quality-scenarios/QS-01-isolamento-dati.md), [QS-02](../quality-scenarios/QS-02-gestione-account.md).

> **Revisione del 14 novembre 2026 (v0.4):** con US-02 gli utenti di prova passano dalla memoria al database (entità `UserAccount`, password salvata come hash). Si accede con lo username o con l'email. `IdentityQueryService.currentUser()` senza utente autenticato lancia `AuthenticationCredentialsNotFoundException`. I nomi dei ruoli in codice sono quelli di `UserRole`. Proposta, da validare con il gruppo.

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
* Il modulo `identity` possiede utenti, ruoli e credenziali. Gli altri moduli ricevono l'utente corrente tramite `identity.api`, senza leggere la sua tabella.
* Il canale è HTTPS (vedi la [deployment view](../architecture/05-deployment-view.md)).

## Alternative considerate

| Alternativa | Perché non è stata scelta |
| --- | --- |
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
