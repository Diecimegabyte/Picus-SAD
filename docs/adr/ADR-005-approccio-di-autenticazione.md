# ADR-005: Approccio di autenticazione

> **Versione 0.2 dell'11/11/2026** · Stato: **Proposto** (bozza da validare con il gruppo) · Fonti: slide ADD della docente (Initial technology baseline, role-based access control), [US-02 e US-03](../requirements/04-product-backlog.md), [QS-01](../quality-scenarios/QS-01-isolamento-dati.md), [QS-02](../quality-scenarios/QS-02-gestione-account.md).

> **Revisione dell'11 novembre 2026 (v0.2):** aggiunta la sezione sui tempi di introduzione di Spring Security: non entra nella base tecnica, arriva con US-02 e US-03.

## Contesto

Gli utenti hanno quattro ruoli: Operatore Banco, Operatore OPT, Operatore pagato dal Banco, Amministratore Account (US-03). Il driver "Different user roles" richiede autenticazione e autorizzazione per ruolo. Ogni OPT deve vedere solo i propri dati (QS-01). Le slide indicano Spring Security (**Fonte**). Nell'MVP esiste solo il login (US-02); cambio password e recupero credenziali arrivano dopo. Gli account sono dati di prova.

## Decisione

**Proposta.**

* Autenticazione con Spring Security: login con credenziali (username o email e password), password memorizzate con hash, sessione gestita dal framework.
* Autorizzazione basata sui ruoli per le pagine e le funzioni (quattro ruoli).
* In aggiunta, il filtro per organizzazione si applica nel livello `application`, a partire dall'utente autenticato fornito da `identity.api`, perché il solo controllo per ruolo non impedisce a un'OPT di leggere le pratiche di un'altra.
* Il modulo `identity` possiede utenti, ruoli e credenziali. Gli altri moduli ricevono l'utente corrente tramite `identity.api`, senza leggere la sua tabella.
* Il canale è HTTPS (vedi la [deployment view](../architecture/05-deployment-view.md)).

## Alternative considerate

| Alternativa | Perché non è stata scelta |
| --- | --- |
| Autenticazione costruita a mano | Rischio di errori di sicurezza e lavoro inutile. Spring Security è nella baseline |
| Provider di identità esterno (OAuth2, SPID) | Il committente non lo chiede per gli utenti. Per ora non ci sono utenti esterni da federare. Da rivalutare se emergono requisiti (il portale ministeriale usa probabilmente SPID, ma è un sistema esterno, OQ-15) |
| Solo controllo per ruolo, senza filtro per organizzazione | Non soddisfa QS-01 |
| Autenticazione biometrica | Opzione facoltativa non prioritaria, citata in US-02 |

## Conseguenze

* Il login e i ruoli si costruiscono su un framework noto. Con US-02 e US-03 servono la dipendenza Spring Security e dati di prova per gli account (vedi "Tempi di introduzione").
* Il controllo per organizzazione è codice nostro e va coperto dalla matrice di test di QS-01.
* Le regole di autorizzazione dettagliate (matrice ruolo-funzione) e il perimetro dell'audit sono nell'[architecture backlog](../architecture/07-architecture-backlog.md) (AB-01, AB-02).
* Non sono decisi i nomi dei ruoli in codice e la durata della sessione.
* Gli operatori di tipo 3 non hanno account (OQ-01): non sono utenti di questo meccanismo.

## Tempi di introduzione

**Proposta** (decisione del PO dell'11/11, da confermare nella sessione di validazione del gruppo). Spring Security non entra nella base tecnica dello skeleton: arriva con US-02 e US-03. Lo skeleton usa un'OPT fissa, come specificato in [06-walkthrough-mvp-e-walking-skeleton.md](../architecture/06-walkthrough-mvp-e-walking-skeleton.md), e un login non ancora progettato bloccherebbe ogni pagina. Conseguenza: QS-01 sullo skeleton è dimostrabile solo in parte.
