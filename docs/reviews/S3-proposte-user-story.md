# Proposte di user story per lo Sprint S3

> **Bozza del 20/11/2026** · Stato: **proposta da discutere nello Sprint Planning S3**. Nessuna issue è stata ancora creata e nessuna stima è stata assegnata: punti e priorità li decide il team in planning.

## 1. Perché queste proposte

[ADR-005](../adr/ADR-005-approccio-di-autenticazione.md) e la [deployment view](../architecture/05-deployment-view.md) danno per scontato che il canale tra browser e `picus.jar` sia **HTTPS** (supporto a QS-01, riservatezza). L'applicazione però oggi gira solo in HTTP: in `application.yml` non c'è configurazione `server.ssl` e `picus.base-url` vale `http://localhost:8080`. I link di reset password e il cookie di sessione viaggiano quindi in chiaro.

Le altre proposte sono piccole lacune di sicurezza emerse nella lettura di `SecurityConfiguration` e i passi verso il primo deploy reale già previsti da [ADR-004](../adr/ADR-004-strategia-di-persistenza.md) (K5). Il logging degli accessi negati richiesto da QS-04 esiste già, quindi non è tra le proposte.

Gli ID seguono la regola del [backlog](../requirements/04-product-backlog.md): gli ID eliminati (US-10, US-22, US-25) non si riusano, quindi le nuove storie partono da **US-26**.

## 2. Storie nuove

### US-26: Accesso cifrato all'applicazione (HTTPS)
* **Epic:** EPIC-01 | **Priorità proposta:** Alta
* **Descrizione:** Come **utente di PICUS (qualsiasi ruolo)**, voglio **che credenziali e dati delle richieste viaggino cifrati**, in modo che **nessuno sulla rete possa leggerli o rubarmi la sessione**.
* **Criteri di accettazione:**
  1. L'applicazione risponde in HTTPS; una richiesta HTTP viene reindirizzata a HTTPS.
  2. Il cookie di sessione ha i flag `Secure` e `HttpOnly`; le risposte HTTPS inviano l'header HSTS.
  3. I link di reset password usano `https://` (`picus.base-url`).
  4. Per la demo locale si usa un certificato autofirmato o generato con mkcert; la procedura è in `SETUP.md` e la chiave privata non entra nel repository.
  5. Un test verifica il redirect da HTTP e il flag `Secure` del cookie.
* **Ipotesi e dubbi:** certificato e dominio dell'ambiente reale restano nell'architecture backlog (AB-04). Si può aprire anche come `[TECHNICAL TASK]`; la proposta è tenerla come storia perché il valore per l'utente (riservatezza) è dimostrabile in review.
* **Collegamenti:** QS-01, ADR-005, deployment view.
* **Dipendenze:** nessuna.

### US-27: Protezione del login dai tentativi ripetuti
* **Epic:** EPIC-01 | **Priorità proposta:** Media
* **Descrizione:** Come **utente di PICUS**, voglio **che il mio account sia protetto da chi prova molte password**, in modo che **nessuno possa indovinare le mie credenziali per tentativi**.
* **Criteri di accettazione:**
  1. Dopo N tentativi falliti consecutivi l'account viene bloccato temporaneamente (N e durata da decidere in planning).
  2. Il messaggio di errore resta generico e non rivela se l'username esiste.
  3. Un accesso riuscito o lo scadere del blocco azzerano il conteggio; il blocco è registrato nel log.
  4. Un test copre blocco e sblocco.
* **Ipotesi e dubbi:** l'Amministratore Account può sbloccare a mano? Da chiarire.
* **Dipendenze:** US-02.

### US-28: Scadenza della sessione per inattività
* **Epic:** EPIC-01 | **Priorità proposta:** Media
* **Descrizione:** Come **operatore che usa un PC condiviso in un'OPT**, voglio **che la sessione si chiuda dopo un periodo di inattività**, in modo che **chi usa il PC dopo di me non entri nel mio account**.
* **Criteri di accettazione:**
  1. Dopo il tempo di inattività configurato (valore da decidere) la sessione scade.
  2. Alla richiesta successiva l'utente torna al login con un messaggio che spiega la scadenza.
  3. Il valore è in configurazione, non nel codice.
* **Dipendenze:** US-02.

## 3. Technical task proposti

| Task | Motivazione | Riferimenti |
| --- | --- | --- |
| Migrazioni dello schema con Flyway e baseline | ADR-004 (K5) le attiva "al primo deploy reale": se HTTPS prepara il deploy, conviene farle nello stesso sprint | ADR-004 |
| Profilo PostgreSQL eseguibile | Lo spike #43 ha già verificato il modello su PostgreSQL; manca un profilo per avviarlo. È un prerequisito di AB-04 | ADR-004, spike #43 / PR #74 |

## 4. Storie già nel backlog da considerare prima

| Storia | Motivo |
| --- | --- |
| US-12a, US-12b, US-12c (#124, #125, #126) | Create il 20/11, formano una catena unica |
| US-14 (#18) | Prova di lettura, "di vitale importanza" per il committente; dipende da US-12 |
| US-19 (#2) | Import CSV, priorità Alta da S1; US-02 ne dipende |
| #70 | Completamento dello stack MVP ancora aperto |

## 5. Composizione proposta dello sprint

* **Obiettivo funzionale:** US-12a → US-12c e US-14.
* **Obiettivo di sicurezza:** US-26, più US-27 se la capacità lo consente.
* US-28 e i technical task restano candidati in base alla velocità registrata in S2.
