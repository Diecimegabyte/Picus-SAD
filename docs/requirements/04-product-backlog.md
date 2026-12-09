# Attività 5: Product Backlog Iniziale

> **Versione 0.5 del 01/12/2026** · Stato: **esiti del Refinement del 4/11 e richieste informali (PDF 01) recepiti**, decisioni del team e del PO da validare con il committente · Fonti: appunti della lezione, risposte del committente (seconda tornata). Le storie derivano da fonti (US-13 dal PDF 01 §5.4, già non verificata nel readme S1). Aggiornata con gli esiti del Backlog Refinement del 4/11 e, il 24/11, con le decisioni del PO su US-06.

> **Revisione del 1 dicembre 2026 (v0.5):** registrate le storie US-29…US-35, aperte come issue il 30/11 ([#191](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/191)…[#197](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/197)). Sono proposte da validare; l'Epic assegnata è una proposta.
>
> **Revisione dell'11 novembre 2026 (v0.3):** quattro stati in US-07, US-09, US-11, US-23; campi della scheda da Appendice B del PDF 01 (US-15); US-13 con fonte PDF 01 §5.4; nota sul responsabile privacy (US-16); OQ-21 tra le ipotesi di US-05; MVP a 6 storie; chiariti i due passaggi della richiesta (l'OPT richiedente la invia al Banco, il Banco la inoltra a un erogatore) e i due ruoli OPT richiedente e OPT erogatrice in US-05, US-07 e US-09, senza cambi di perimetro.

Il seguente Product Backlog raccoglie **29 User Story** prioritizzate, coprendo le 6 Epic identificate nell'Attività 4. Ogni storia è formulata secondo la sintassi standard Agile ed è corredata da criteri di accettazione verificabili, priorità (Alta, Media, Bassa), ipotesi, dubbi e dipendenze.

---

## 5.1 Struttura e Sintassi delle User Story

* **Sintassi:** *Come [ruolo], voglio [obiettivo], in modo da [beneficio].*
* **Priorità:** Alta (Essenziale per MVP/Flusso principale), Media (Importante), Bassa (Desiderabile/Successiva).
* **Ruoli del sistema:** Operatore Banco, Operatore OPT, Operatore pagato dal Banco (interno o esterno sul territorio), Amministratore Account.

## 5.2 Registro delle Modifiche (revisioni del 3 novembre e dell'11 novembre 2026)

Gli ID delle storie esistenti sono rimasti invariati. Le storie nuove hanno ID da US-19 a US-24, più US-08a e US-08b nate dallo split di US-08. US-10, US-22 e US-25 sono state eliminate il 4/11.

| Storia | Modifica | Fonte |
| :--- | :--- | :--- |
| US-01 | Attore Amministratore Account. Creazione manuale e revoca. Credenziali inviate fuori dall'app. Priorità Alta → Media | Appunti: ruolo dedicato, import CSV |
| US-02 | Vale per tutti i ruoli, non solo per gli operatori. Dipende da US-19 | Appunti |
| US-03 | Quattro ruoli (aggiunto Amministratore Account) | Appunti |
| US-04 | Misure: 12 → 11 più «Altro» | Appunti, PDF 01 Appendice A (C2 spiegata) |
| US-05 | Aggiunta la capacità di erogazione (obbligatoria). Tolto "in tempo reale". I dati quantitativi passano a US-21 | PDF seconda tornata |
| US-06 | Tre tipologie di operatore e contatti. I volontari non sono operatori | PDF seconda tornata |
| US-07 | Corretto il refuso "Como". La richiesta entra nella coda FIFO con stato "Inviata", visibile all'OPT | Appunti, PDF, Refinement del 4/11 |
| US-08a, US-08b | Riscritta con i criteri ordinati del committente (il Banco decide) e **divisa in due** nel Refinement del 4/11: US-08a (misura e prossimità, scelta libera del Banco), US-08b (precedenza agli operatori del programma, meno appuntamenti assegnati, Centro PICUS a distanza). Stima del team prima dello split: 8 | PDF seconda tornata, Refinement del 4/11 |
| US-09 | Riscritta come ciclo sequenziale con accetta/rifiuta. Priorità Media → Alta. Il passaggio al candidato successivo avviene solo per rifiuto esplicito. Il rifiuto finale del Banco chiude la richiesta: l'OPT ne invia una nuova | PDF seconda tornata, decisione del team del 4/11 |
| US-10 | Eliminata il 4/11 (modifica del team). Il conteggio degli appuntamenti assegnati nasce dall'accettazione registrata in US-09. L'ID resta libero | Decisione del team del 4/11 |
| US-22 | Eliminata il 4/11 (modifica del team): gli appuntamenti non sono gestiti dal sistema, quindi non serve un calendario. L'ID resta libero | Decisione del team del 4/11 |
| US-11 | Riscritta come stato della richiesta e notifica dell'esito. Il Refinement del 4/11 ha deciso che anche lo stato intermedio può essere visto dall'OPT. I valori degli stati sono una **nostra proposta** | Refinement del 4/11 |
| US-12 | Destinatari: OPT, gruppi di OPT, operatori, gruppi di operatori. Priorità Media → Alta | PDF seconda tornata |
| US-14 | Prova di lettura di "vitale importanza". Priorità Bassa → Alta | Appunti |
| US-15 | Compilata dagli operatori pagati dal Banco. Campi in verifica | PDF seconda tornata, OQ-06 |
| US-16 | Tolto il ruolo "Responsabile Privacy". Priorità Alta → Media | Appunti |
| US-17 | Il riepilogo include i dati di Sezione 1. Il portale non accetta upload: serve da supporto all'inserimento manuale | Appunti, PDF |
| US-18 | Il promemoria usa il canale di US-12 | PDF seconda tornata |
| US-05, US-07, US-09 | Nuovi titoli di US-07 ("Invio della Richiesta dall'OPT Richiedente al Banco") e US-09 ("Inoltro della Richiesta dal Banco all'Erogatore: Proposta Sequenziale e Rifiuti"): l'OPT richiedente invia la richiesta al Banco (US-07), il Banco la inoltra a un erogatore, che può essere un'OPT erogatrice, un operatore pagato dal Banco o il Centro PICUS (US-09). US-05 lega la dichiarazione delle misure al ruolo di OPT erogatrice. Chiariti i due versi OPT richiedente, Banco, erogatore; nessun cambio di perimetro | Chiarimento dell'11/11 |
| US-07, US-09, US-11, US-23 | Nuovi nomi degli stati: *Inviata*, *In lavorazione*, *Accettata*, *Rifiutata* (decisione del PO dell'11/11, da validare con il gruppo e il committente). Il Banco prende in carico (stato *In lavorazione*) con US-23 | Decisione del PO dell'11/11 |
| US-09 | Criterio 2 e 6: la risposta del candidato con account (OPT erogatrice, Operatore pagato dal Banco) la dà il candidato dal proprio account; per il Centro PICUS la registra il Banco | Decisione del PO del 18/11/2026, OQ-01 |
| US-09 | Criterio 3: dopo un rifiuto il Banco può riproporre la richiesta anche a un candidato già interpellato; ogni tentativo ha un proprio identificativo e resta nello storico. L'erogatore può tornare disponibile nei giorni interessati, anche per accordi presi fuori da PICUS (decisione del PO del 15/11, validata da Matteo e Suman il 16/11) | Issue #13, AB-12 |
| US-25 | Eliminata nel Refinement del 4/11: gli erogatori fuori programma sono esclusi dalla baseline in attesa di conferma (OQ-09). L’ID resta libero | Refinement del 4/11 |
| US-19, US-21…US-24 | Nuove storie (import CSV, dati Sezione 1, coda FIFO, gruppi di destinatari) | Appunti, PDF |
| US-29…US-35 | Nuove storie dalle issue aperte il 30/11 (promemoria, email, capacità e carico, verifica in due passaggi, export CSV, anagrafica OPT, registro attività). US-26…US-28 restano riservati alle proposte in [S3-proposte-user-story.md](../reviews/S3-proposte-user-story.md) | Issue #191…#197 |
---

## EPIC-01: Account, Ruoli e Catalogo delle Misure

### US-19: Import degli Account da File CSV
* **ID:** US-19 | **Epic:** EPIC-01 | **Priorità:** Alta
* **Stakeholder Principale:** Amministratore Account
* **Descrizione:** Come **Amministratore Account**, voglio **importare il file CSV generato da SAP per creare gli account di OPT e operatori pagati dal Banco**, in modo da **avviare la piattaforma senza inserire a mano centinaia di account**.
* **Criteri di Accettazione:**
  1. L'Amministratore carica un file CSV e il sistema ne valida la struttura prima dell'import.
  2. Per ogni riga valida il sistema crea un account (un account per OPT, uno per ogni operatore pagato dal Banco).
  3. Il sistema mostra un riepilogo con righe importate, righe scartate e motivo dello scarto.
  4. Gli account importati restano attivi finché non vengono disattivati (US-01). Le credenziali non sono inviate dal sistema.
* **Ipotesi e Dubbi:** Formato e colonne del CSV, gestione delle OPT nate o cessate nel tempo e inclusione degli operatori nel file (OQ-05).
* **Dipendenze:** Nessuna (l'account dell'Amministratore è predisposto in fase di installazione).

### US-01: Gestione Manuale e Revoca degli Account
* **ID:** US-01 | **Epic:** EPIC-01 | **Priorità:** Media
* **Stakeholder Principale:** Amministratore Account
* **Descrizione:** Come **Amministratore Account**, voglio **creare, modificare e revocare singoli account di OPT e di operatori pagati dal Banco**, in modo da **gestire eccezioni e cessazioni senza attendere un nuovo import**.
* **Criteri di Accettazione:**
  1. L'Amministratore può creare un account OPT (ragione sociale, comune, indirizzo, codice fiscale, referente) o un account operatore (tipologia, nome, contatti).
  2. Il sistema non invia le credenziali. L'Amministratore le comunica al di fuori dell'applicazione.
  3. L'Amministratore può disattivare o revocare un account in qualsiasi momento.
  4. Una volta revocato l'account, l'utente non può più accedere al sistema né visualizzare i propri dati storici.
  5. Solo l'Amministratore Account può eseguire queste operazioni.
* **Ipotesi e Dubbi:** Un unico account per OPT è sufficiente per la prima fase. Chi ricopre il ruolo di Amministratore Account è da definire (OQ-05).
* **Dipendenze:** US-02.

### US-02: Accesso e Recupero Credenziali
* **ID:** US-02 | **Epic:** EPIC-01 | **Priorità:** Alta
* **Stakeholder Principale:** Tutti gli utenti (Operatore Banco, Operatore OPT, Operatore pagato dal Banco, Amministratore Account)
* **Descrizione:** Come **utente del sistema**, voglio **disporre di un accesso personale con procedura di recupero credenziali**, in modo da **accedere in sicurezza alle funzionalità del mio ruolo**.
* **Criteri di Accettazione:**
  1. L'utente può accedere inserendo username/email e password.
  2. Il sistema forza il cambio password al primo accesso.
  3. In caso di smarrimento, l'utente può richiedere il reset via email tramite link temporaneo sicuro.
* **Ipotesi e Dubbi:** L'autenticazione con credenziali classiche è ritenuta sufficiente. La biometrica resta un'opzione facoltativa non prioritaria.
* **Dipendenze:** esistenza degli account, creati con US-01 o importati con US-19.

### US-03: Controllo Accessi basato sui Ruoli (RBAC e Isolamento Dati)
* **ID:** US-03 | **Epic:** EPIC-01 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore OPT, Operatore Banco, Amministratore Account
* **Descrizione:** Come **Operatore OPT**, voglio **visualizzare esclusivamente le informazioni e le richieste relative alla mia organizzazione**, in modo che **sia garantita la riservatezza e l'isolamento dei dati tra diverse OPT**.
* **Criteri di Accettazione:**
  1. Un'OPT autenticata può visualizzare soltanto i propri dati anagrafici, le proprie richieste e le comunicazioni ricevute.
  2. L'OPT non può accedere in alcun modo alle richieste o ai dati di altre OPT.
  3. L'operatore del Banco dispone di una vista globale di coordinamento su tutte le OPT e tutte le pratiche regionali.
  4. L'operatore pagato dal Banco accede soltanto alla propria scheda trimestrale e alle proposte a lui indirizzate.
  5. L'Amministratore Account può gestire solo gli account, senza accedere a richieste o schede.
* **Ipotesi e Dubbi:** Storia trasversale di tipo Enabler (abilita le altre storie).
* **Dipendenze:** US-02.

### US-04: Gestione del Catalogo Misure da parte del Banco
* **ID:** US-04 | **Epic:** EPIC-01 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **aggiungere, modificare, disattivare o riattivare le misure presenti nel catalogo**, in modo da **adeguare tempestivamente l'offerta di aiuti senza richiedere l'intervento di uno sviluppatore**.
* **Criteri di Accettazione:**
  1. Il Banco può consultare l'elenco iniziale delle 11 misure standardizzate dal Ministero (es. *Accoglienza e ascolto*, *Sostegno psicologico*, *Educativa alimentare*, ecc.).
  2. Il Banco può modificare la descrizione o la tipologia di una misura esistente, disattivarla e riattivarla. Le misure non si eliminano: la disattivazione è reversibile e conserva lo storico delle richieste.
  3. Il Banco può inserire nuove misure, che diventano subito selezionabili nelle richieste.
* **Ipotesi e Dubbi:** Le misure sono 11 più la voce «Altro da definire» (le 12 voci del PDF 01 contano anche «Altro», C2). Si ipotizza una tracciabilità leggera (data e autore dell'ultima modifica) senza storico completo. Decisione del PO del 16/11/2026: niente eliminazione, la disattivazione si annulla con Riattiva.
* **Dipendenze:** US-02.

---

## EPIC-02: Disponibilità degli Erogatori e Mappatura Territoriale

### US-05: Dichiarazione delle Misure Erogate e della Capacità di Erogazione
* **ID:** US-05 | **Epic:** EPIC-02 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore OPT
* **Descrizione:** Come **Operatore OPT**, voglio **indicare quali misure la mia organizzazione eroga e quando può erogarle**, in modo che **il Banco possa individuarmi come potenziale erogatore per altre OPT**. Con questa dichiarazione l'OPT può essere proposta dal Banco come **OPT erogatrice** (US-09).
* **Criteri di Accettazione:**
  1. L'OPT visualizza il catalogo e seleziona le misure effettivamente svolte presso la propria struttura.
  2. Per ogni misura selezionata l'OPT indica la **capacità di erogazione** (quando può erogarla). Il dato è obbligatorio.
  3. Le informazioni sono consultabili dal Banco e modificabili dall'OPT in qualsiasi momento.
* **Ipotesi e Dubbi:** Capacità di erogazione: il PO ha deciso il 16/11 fasce orarie precise impostate dall'OPT (es. 08:00–17:00; OQ-07, #80). La ricorrenza settimanale per misura resta un'ipotesi. La disponibilità in tempo reale non è richiesta. Il PO ha deciso il 18/11 che l'OPT modifica in autonomia le proprie misure e la capacità, come nel criterio 3, e che il Banco le consulta in sola lettura (OQ-21).
* **Dipendenze:** US-02, US-04.

### US-06: Profilazione e Mappatura degli Operatori
* **ID:** US-06 | **Epic:** EPIC-02 | **Priorità:** Media
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **registrare la tipologia, la qualifica, il territorio e le misure erogabili di ciascun operatore**, in modo da **poterli proporre per le richieste territoriali o a distanza**.
* **Criteri di Accettazione:**
  1. La scheda dell'operatore indica la tipologia: interno pagato dal Banco, esterno sul territorio pagato dal Banco, esterno messo a disposizione da un'OPT. In quest'ultimo caso è indicata anche l'OPT di appartenenza.
  2. La scheda contiene qualifica (es. assistente sociale, psicologo), territorio coperto, modalità (presenza o distanza), telefono ed email.
  3. I due psicologi interni del Centro PICUS sono contrassegnati come disponibili per le visite a distanza.
  4. Volontari e personale delle OPT non sono registrati come operatori.
* **Ipotesi e Dubbi:** Un operatore può svolgere più misure. Come viene contattato l'operatore di tipo 3, che non ha account (OQ-01). Le OPT stesse comunicano via SMS o email con questi operatori di tipo 3.
  * **Decisioni del PO del 24/11/2026 (da validare con il committente):**
    1. Operatore di tipo 3: la proposta arriva all'OPT di appartenenza, che si interfaccia con il suo operatore fuori da PICUS e risponde dal proprio account (OQ-01). L'OPT non riceve i propri operatori come candidati per le proprie richieste.
    2. Le OPT non hanno operatori a distanza: il tipo 3 è sempre in presenza.
    3. I due psicologi del Centro PICUS sono personale interno del Banco, disponibili a distanza. Il Centro resta il ripiego a distanza di US-08b.
    4. Il territorio è il comune principale più gli altri comuni coperti (codici ISTAT). La prossimità di US-08a usa il comune più vicino tra quelli coperti.
  * Guida e stato di attuazione: [21-us-06-profilazione-operatori.md](../sviluppo/21-us-06-profilazione-operatori.md).
* **Dipendenze:** US-02, US-04.

---

## EPIC-03: Inoltro e Coordinamento delle Richieste di Servizio

### US-07: Invio della Richiesta dall'OPT Richiedente al Banco
* **ID:** US-07 | **Epic:** EPIC-03 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore OPT (OPT richiedente)
* **Descrizione:** Come **Operatore OPT (OPT richiedente)**, voglio **inviare una richiesta di servizio al Banco selezionando una misura a catalogo per un singolo assistito o nucleo familiare**, in modo da **attivare l'iter di presa in carico in totale assenza di dati personali identificativi**.
* **Criteri di Accettazione:**
  1. Il form di richiesta permette di selezionare la misura, il tipo di destinatario (singolo o nucleo) e una nota sintetica sul bisogno.
  2. Il sistema impedisce l'inserimento di nomi, cognomi, codici fiscali o indirizzi della persona assistita nei campi strutturati.
  3. Alla richiesta viene assegnato un codice identificativo univoco (ID Pratica) e la richiesta entra nella coda del Banco (US-23) con stato "Inviata", visibile all'OPT (US-11).
  4. L'OPT richiedente non sceglie e non contatta l'erogatore: l'inoltro verso un'OPT erogatrice, un operatore o il Centro PICUS è del Banco (US-09).
* **Ipotesi e Dubbi:** Verificare con il committente se servono informazioni di contesto non identificative (es. fascia d'età). Il blocco dei dati personali nel testo libero non è verificabile al 100%: va trattato come misura di minimizzazione.
* **Dipendenze:** US-03, US-04.

### US-23: Coda Cronologica delle Richieste (FIFO)
* **ID:** US-23 | **Epic:** EPIC-03 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **vedere le richieste in ordine di arrivo**, in modo da **gestirle in modo equo e senza perderne nessuna**.
* **Criteri di Accettazione:**
  1. La coda mostra le richieste in ordine cronologico, senza priorità per urgenza.
  2. Il Banco può prendere in carico la richiesta più vecchia in attesa. Con la presa in carico lo stato passa da *Inviata* a *In lavorazione* (US-11).
  3. Il Banco vede l'elenco delle richieste ferme da più giorni (soglia configurabile).
* **Ipotesi e Dubbi:** Il sistema garantisce la presa in carico, non la soddisfazione della richiesta. Non è previsto uno SLA rigido (OQ-02).
* **Dipendenze:** US-07.

### US-08a: Suggerimento dei Candidati per Misura e Prossimità
* **ID:** US-08a | **Epic:** EPIC-03 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **vedere i candidati che erogano la misura richiesta, ordinati per vicinanza all'OPT richiedente**, in modo da **scegliere rapidamente a chi proporre la richiesta**.
* **Criteri di Accettazione:**
  1. Il sistema considera solo i soggetti che erogano la misura richiesta.
  2. Li ordina per prossimità: prima lo stesso comune, poi i comuni confinanti.
  3. Il Banco può scegliere un candidato diverso da quello suggerito.
* **Ipotesi e Dubbi:** La scelta e l'assegnazione restano del Banco. Come si calcola la distanza tra comuni (OQ-08) e se la scelta diversa richiede una motivazione (OQ-03). Nata dallo split di US-08 nel Refinement del 4/11.
* **Dipendenze:** US-05, US-06, US-23.

### US-08b: Affinamento dell'Ordine dei Candidati
* **ID:** US-08b | **Epic:** EPIC-03 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **che a parità di distanza il sistema dia la precedenza agli operatori del programma e a chi ha meno appuntamenti assegnati, e che proponga il Centro PICUS a distanza se nessuno è disponibile in zona**, in modo da **distribuire il carico in modo equo e non lasciare senza risposta una richiesta**.
* **Criteri di Accettazione:**
  1. A parità di distanza, il sistema mette prima gli operatori del programma e poi le OPT erogatrici.
  2. Tra i rimanenti, mette prima chi ha meno appuntamenti assegnati.
  3. Se nessuno è disponibile in zona, propone il Centro PICUS in modalità remota.
* **Ipotesi e Dubbi:** L'ordine dei criteri è quello indicato dal committente. Il conteggio degli appuntamenti assegnati nasce dalle accettazioni registrate (US-09). Nata dallo split di US-08 nel Refinement del 4/11.
* **Dipendenze:** US-08a, US-09.

### US-09: Inoltro della Richiesta dal Banco all'Erogatore: Proposta Sequenziale e Rifiuti
* **ID:** US-09 | **Epic:** EPIC-03 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore Banco, Operatore OPT (OPT erogatrice), Operatore pagato dal Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **inoltrare la richiesta ricevuta dall'OPT richiedente a un candidato erogatore per volta (un'OPT erogatrice, un operatore pagato dal Banco o il Centro PICUS) e passare al successivo in caso di rifiuto**, in modo da **trovare un erogatore disponibile senza interpellare più soggetti in parallelo**.
* **Criteri di Accettazione:**
  1. Il Banco inoltra la proposta a un solo candidato, che è un'OPT erogatrice, un operatore pagato dal Banco o il Centro PICUS. La richiesta è *In lavorazione* e i rifiuti intermedi non cambiano lo stato.
  2. Il candidato può accettare o rifiutare la proposta. La risposta la dà il candidato dal proprio account (OPT erogatrice, Operatore pagato dal Banco); per il Centro PICUS, che non ha account, la registra il Banco (decisione del PO del 18/11/2026).
  3. In caso di rifiuto del candidato, il Banco propone la richiesta a un altro candidato oppure di nuovo a uno già interpellato.
  4. L'ultimo candidato in elenco è il Centro PICUS in modalità remota (US-08b).
  5. Se non esiste alcuna soluzione, il Banco rifiuta la richiesta (stato *Rifiutata*) e ne informa l'OPT richiedente (US-11). La richiesta si chiude: se serve ancora, l'OPT ne invia una nuova.
  6. Quando un candidato accetta, lo stato diventa *Accettata*. Conta come appuntamento assegnato a quel candidato (criterio 2 di US-08b). Il Banco non registra l'accettazione di un candidato con account.
* **Ipotesi e Dubbi:** Non esiste un servizio di emergenza (non è un 118). Il committente parla solo di rifiuto: il passaggio automatico per mancata risposta non è previsto (scelta del team, da validare). Il PDF 01 (§5.3) prevede però che l'operatore confermi l'appuntamento (C7, OQ-17 riaperta). Restano aperti come viene contattato l'operatore di tipo 3 (OQ-01). La motivazione del rifiuto è facoltativa (OQ-11, decisione del PO del 18/11/2026).
* **Dipendenze:** US-08a.

---

## EPIC-04: Stato ed Esito delle Richieste

### US-11: Stato della Richiesta e Notifica dell'Esito
* **ID:** US-11 | **Epic:** EPIC-04 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore OPT, Operatore Banco
* **Descrizione:** Come **Operatore OPT**, voglio **vedere a che punto è la mia richiesta e ricevere una notifica quando viene accettata o rifiutata**, in modo da **conoscere l'esito senza chiedere al Banco e comunicarlo all'assistito**.
* **Criteri di Accettazione:**
  1. L'OPT vede lo stato di ogni propria richiesta. Stati proposti: *Inviata* (creata dall'OPT, in coda), *In lavorazione* (presa in carico dal Banco, proposta ai candidati uno per volta), *Accettata*, *Rifiutata*.
  2. Quando la proposta corrente è accettata secondo US-09, lo stato diventa *Accettata* e l’OPT richiedente riceve una notifica interna. Nel dettaglio l’OPT vede nome operativo, tipo e comune dell’erogatore finale (feedback PO del 18/11, PR #114).
  3. Quando il Banco rifiuta la richiesta, lo stato diventa *Rifiutata* e l'OPT riceve una notifica con l'eventuale motivazione sintetica (facoltativa, OQ-11). L'OPT può inviare una nuova richiesta.
  4. Durante i tentativi, l’OPT vede *In lavorazione*. Candidati intermedi e storico dei tentativi restano riservati al Banco.
* **Ipotesi e Dubbi:** Il Refinement del 4/11 ha deciso che l'OPT può vedere anche lo stato intermedio. **L'elenco dei quattro stati è una nostra proposta**, decisione del PO dell'11/11 da validare con il gruppo e il committente. Per OQ-04 il PO ha scelto il canale interno il 13/11, da validare con il committente. La motivazione del rifiuto è facoltativa (OQ-11, decisione del PO del 18/11/2026). Il criterio 4 è un'ipotesi di minimizzazione: da validare. Il PDF 01 suggerisce altri stati (C8, OQ-19).
* **Dipendenze:** US-07, US-09.

---

## EPIC-05: Modulo Comunicazioni e Notifiche Centralizzate

### US-12: Invio Comunicazioni da parte del Banco
* **ID:** US-12 | **Epic:** EPIC-05 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **inviare comunicazioni, avvisi e promemoria a tutte le OPT, a un gruppo di OPT, a tutti gli operatori o a un gruppo di operatori**, in modo da **trasmettere informazioni istituzionali con un canale unico**.
* **Criteri di Accettazione:**
  1. Il Banco inserisce oggetto, testo e sceglie la tipologia di destinatari: tutte le OPT, un gruppo di OPT, tutti gli operatori, un gruppo di operatori.
  2. La comunicazione appare nell'area comunicazioni dei destinatari e genera una notifica.
  3. Lo stesso meccanismo serve i promemoria di scadenza della scheda trimestrale.
* **Ipotesi e Dubbi:** Il canale di notifica (in-app, SMS o email) è da decidere (OQ-04).
* **Dipendenze:** US-02, US-03.

### US-24: Gestione dei Gruppi di Destinatari
* **ID:** US-24 | **Epic:** EPIC-05 | **Priorità:** Media
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **definire gruppi di OPT e di operatori**, in modo da **indirizzare le comunicazioni solo ai destinatari interessati**.
* **Criteri di Accettazione:**
  1. Il Banco crea, modifica ed elimina gruppi di OPT e gruppi di operatori.
  2. I gruppi possono essere composti per tipologia (es. parrocchie, Comuni, Protezioni Civili) o a mano.
  3. Il Banco può escludere singoli destinatari da un invio.
* **Ipotesi e Dubbi:** Gruppi persistenti o creati di volta in volta (OQ-12).
* **Dipendenze:** US-12.

### US-13: Invio Allegati nelle Comunicazioni
* **ID:** US-13 | **Epic:** EPIC-05 | **Priorità:** Media
* **Stakeholder Principale:** Operatore Banco, Operatore OPT
* **Descrizione:** Come **Operatore del Banco**, voglio **allegare documenti alle comunicazioni**, in modo da **fornire modulistica o circolari informative**.
* **Criteri di Accettazione:**
  1. Il Banco può caricare uno o più allegati (PDF, DOCX, XLSX; max 10 MB) durante la composizione.
  2. Il destinatario può scaricare l'allegato dall'area comunicazioni.
* **Ipotesi e Dubbi:** Fonte: PDF 01 §5.4 (le comunicazioni possono includere documenti allegati). Formati e limite di 10 MB sono ipotesi del team, da validare con l'infrastruttura.
* **Dipendenze:** US-12.

### US-14: Notifiche e Conferma di Lettura
* **ID:** US-14 | **Epic:** EPIC-05 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore Banco, Operatore OPT
* **Descrizione:** Come **Operatore del Banco**, voglio **avere la prova che ogni destinatario ha letto una comunicazione e vedere chi non l'ha letta**, in modo da **rispettare le scadenze ministeriali senza solleciti telefonici**.
* **Criteri di Accettazione:**
  1. Quando il destinatario apre la comunicazione, il sistema registra data e ora di lettura e il destinatario può confermarla.
  2. La notifica resta visibile finché la comunicazione non è letta.
  3. Il Banco vede la percentuale di lettura e l'elenco dei destinatari che non hanno ancora letto.
  4. Il log di lettura è conservato per tracciabilità.
* **Ipotesi e Dubbi:** Se il sollecito automatico ai non lettori sia previsto (OQ-13). Con una Web App la notifica in-app non raggiunge chi non la apre: dipende dal canale scelto (OQ-04).
* **Dipendenze:** US-12.

---

## EPIC-06: Monitoraggio Trimestrale, Amministrazione e Reporting

### US-15: Compilazione Digitale della Scheda Trimestrale
* **ID:** US-15 | **Epic:** EPIC-06 | **Priorità:** Alta
* **Stakeholder Principale:** Operatore pagato dal Banco (interno o esterno sul territorio)
* **Descrizione:** Come **Operatore pagato dal Banco**, voglio **compilare e inviare a sistema la mia scheda di monitoraggio trimestrale**, in modo da **trasmettere i dati sull'attività svolta senza moduli cartacei**.
* **Criteri di Accettazione:**
  1. L'operatore accede a un form diviso in sezioni, come nell'Appendice B del PDF 01: dati anagrafici (nome, cognome, luogo e data di nascita, codice fiscale), tipologia di operatore, tipologia contrattuale, area o livello, impegno e costo (costo orario lordo, ore prestate, trimestre), destinatari aggregati (per categoria) e rete dei servizi con firma dell'operatore.
  2. Le categorie dei destinatari (es. disabili, stranieri, senza dimora, persone accompagnate ai servizi) permettono di contare la stessa persona in più categorie.
  3. La scheda può includere anche persone che hanno fatto accesso diretto al servizio senza richiesta PICUS.
  4. L'operatore invia la scheda al Banco entro la scadenza trimestrale.
  5. Volontari e personale delle OPT non compilano la scheda.
* **Ipotesi e Dubbi:** I campi vengono dall'Appendice B del PDF 01 (Fonte), indicata come contenuto "attualmente noto": da validare con il committente (OQ-06, risposta parziale in attesa di validazione). Come si rappresenta la firma dell'operatore in digitale è da chiarire. Il legame con le richieste tracciate (persone accompagnate ai servizi) è da chiarire (OQ-14).
* **Dipendenze:** US-02, US-06.

### US-21: Inserimento dei Dati Quantitativi di Sezione 1 da parte delle OPT
* **ID:** US-21 | **Epic:** EPIC-06 | **Priorità:** Media
* **Stakeholder Principale:** Operatore OPT
* **Descrizione:** Come **Operatore OPT**, voglio **indicare quante persone hanno ricevuto ciascuna misura, per categoria**, in modo che **la mia attività, compresa quella di volontari e personale, sia rendicontata al Ministero**.
* **Criteri di Accettazione:**
  1. L'OPT inserisce il numero di persone per misura, suddiviso nelle categorie previste dalla scheda operatore.
  2. Nessun dato personale degli assistiti è registrato.
  3. Il Banco consulta i dati aggregati per trimestre.
* **Ipotesi e Dubbi:** Frequenza e momento di inserimento, e modo in cui l'OPT comunica oggi questi dati (OQ-14). Il documento con le categorie ("scheda operatore inviata in precedenza") va recuperato.
* **Dipendenze:** US-05.

### US-16: Protezione dei Dati Personali dell'Operatore nella Scheda
* **ID:** US-16 | **Epic:** EPIC-06 | **Priorità:** Media
* **Stakeholder Principale:** Operatore pagato dal Banco, Operatore Banco
* **Descrizione:** Come **Operatore pagato dal Banco**, voglio **che i miei dati personali e contrattuali nella scheda siano visibili solo a me e al Banco**, in modo da **garantire la riservatezza dei dati amministrativi**.
* **Criteri di Accettazione:**
  1. I dati anagrafici e contrattuali sono visibili soltanto all'operatore stesso e al Banco.
  2. Nessuna OPT può accedere alle schede degli operatori.
* **Ipotesi e Dubbi:** Dipende dai campi della scheda (OQ-06) e dal periodo di conservazione dei dati (OQ-16). Il ruolo "Responsabile Privacy" non è un attore del dominio ed è stato rimosso. Il PDF 01 (§7) lo cita per i tempi di conservazione: non è un utente del sistema, ma un interlocutore del committente per OQ-16 (C10).
* **Dipendenze:** US-15.

### US-17: Esportazione Dati per l'Inserimento nel Portale Ministeriale
* **ID:** US-17 | **Epic:** EPIC-06 | **Priorità:** Media
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **esportare un riepilogo consolidato dei dati del trimestre**, in modo da **semplificare l'inserimento manuale nel portale del Ministero**.
* **Criteri di Accettazione:**
  1. Il Banco genera un riepilogo per il trimestre selezionato, con i dati delle schede e di Sezione 1.
  2. Il sistema calcola i totali aggregati per le categorie richieste dal Ministero.
  3. Il riepilogo è scaricabile in formato Excel o CSV oppure consultabile a schermo.
* **Ipotesi e Dubbi:** Il portale non accetta upload né invii automatici: la compilazione è manuale, campo per campo, e l'accesso è probabilmente con SPID (OQ-15). Il riepilogo serve da supporto, non da import.
* **Dipendenze:** US-15, US-21.

### US-18: Dashboard di Controllo e Scadenze Trimestrali
* **ID:** US-18 | **Epic:** EPIC-06 | **Priorità:** Bassa
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **vedere lo stato di consegna delle schede trimestrali e sollecitare chi è in ritardo**, in modo da **rispettare i tempi di rendicontazione ministeriale**.
* **Criteri di Accettazione:**
  1. La dashboard mostra l'elenco degli operatori e lo stato della scheda (*Bozza*, *Inviata*, *Mancante*).
  2. Il Banco può inviare un sollecito a chi non ha consegnato usando il canale delle comunicazioni (US-12) verso un gruppo di operatori.
* **Ipotesi e Dubbi:** Il promemoria di scadenza è già coperto da US-12. La dashboard aggiunge solo la vista di stato.
* **Dipendenze:** US-12, US-15.

---

## Storie aggiunte il 30/11/2026 (da validare)

Testo ripreso dalle issue. Priorità dalle etichette delle issue; Epic proposta, non ancora concordata. Nessuna stima.

### US-29: Promemoria per le proposte senza risposta
* **ID:** US-29 | **Epic:** EPIC-03 (proposta) | **Priorità:** Alta | **Issue:** [#191](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/191)
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **vedere da quanti giorni una proposta attende risposta e mandare un promemoria al candidato dopo alcuni giorni**, in modo da **non lasciare ferme le pratiche In lavorazione**.
* **Criteri di Accettazione:**
  1. Nel dettaglio della pratica e nell'elenco Banco, una proposta aperta mostra "in attesa da N giorni".
  2. Dopo una soglia configurabile (valore iniziale 3 giorni lavorativi, da confermare) la proposta compare come "da sollecitare" nell'elenco Banco.
  3. Il Banco prepara con un clic un promemoria al candidato, lo rilegge e lo invia come comunicazione di US-12. Il promemoria compare nell'area comunicazioni del candidato.
  4. Il promemoria non contiene dati dell'assistito (QS-03): solo numero della pratica, misura e link.
  5. Test: una proposta oltre la soglia risulta da sollecitare, una entro la soglia no.
* **Dipendenze e note:**
  * Dipende da US-09 (proposta e risposta) e da US-12/US-18 (comunicazioni e sollecito).
  * Da decidere con il committente: soglia in giorni e se il promemoria debba partire in automatico. La proposta qui è di farlo partire a mano, come in US-18.
  * Le notifiche email sono una storia separata.
* **Definition of Ready non ancora soddisfatta:** Informazioni sufficienti per la stima. (soglia da confermare)
* **Implementazione (09/12/2026):** soglia configurabile con valore iniziale 3 giorni lavorativi e promemoria manuale, come proposto nell'issue; entrambe le scelte restano da confermare con il committente. Dettagli in [32-us-29-promemoria-proposte.md](../sviluppo/32-us-29-promemoria-proposte.md).

### US-30: Notifiche email per nuove proposte e comunicazioni
* **ID:** US-30 | **Epic:** EPIC-05 (proposta) | **Priorità:** Media | **Issue:** [#192](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/192)
* **Stakeholder Principale:** Operatore OPT, Operatore pagato dal Banco
* **Descrizione:** Come **OPT o operatore**, voglio **ricevere un'email quando ho una nuova proposta o una nuova comunicazione**, in modo da **accorgermene anche se non entro ogni giorno nella piattaforma**.
* **Criteri di Accettazione:**
  1. Quando un candidato riceve una nuova proposta, il suo account riceve un'email con numero della pratica, misura e link alla pagina delle proposte.
  2. Quando una comunicazione viene inviata, ogni destinatario con email riceve un avviso con titolo e link. Il testo della comunicazione e gli allegati restano nella piattaforma.
  3. Nelle email non ci sono dati dell'assistito né dati personali di terzi (QS-03, GDPR [#170](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/170)).
  4. Senza SMTP configurato l'app funziona come oggi, e un'email non inviata non annulla l'operazione che l'ha generata.
  5. Gli invii a molti destinatari (comunicazione a tutte le OPT) non rallentano la richiesta del Banco: l'invio avviene dopo il commit.
  6. Test: un avviso per una nuova proposta e uno per una comunicazione, con un mail sender finto.
* **Dipendenze e note:**
  * Verificabile in locale con la casella SMTP demo (`/demo/mail`); il collaudo con un relay esterno e account del team resta tracciato in [#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169).
  * Da valutare: un riepilogo giornaliero al posto di un'email per ogni evento, se il committente preferisce meno messaggi.
  * Collegata a EPIC-05 ([#28](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/28)).
* **Definition of Ready:** Soddisfatta ([#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169) riguarda solo il collaudo su relay reale).

### US-31: Capacità e carico dei candidati nella scelta dell’erogatore
* **ID:** US-31 | **Epic:** EPIC-03 (proposta) | **Priorità:** Media | **Issue:** [#193](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/193)
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **vedere, quando scelgo l'erogatore, la capacità dichiarata e le pratiche già accettate da ciascun candidato**, in modo da **non sovraccaricare sempre le stesse OPT**.
* **Criteri di Accettazione:**
  1. Nella tabella dei candidati del dettaglio pratica, ogni riga mostra la capacità dichiarata per quella misura (se presente) e il numero di pratiche accettate.
  2. Se le pratiche accettate raggiungono o superano la capacità dichiarata, la riga lo dice con un testo, non solo con il colore.
  3. Il titolo dei comuni sulla mappa dei candidati (PR [#190](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/190)) riporta lo stesso dato in forma breve.
  4. I conteggi arrivano con una query per tutti i candidati, non una per riga (come `countAcceptedProposalsByProviderId`).
  5. Test: un candidato oltre la capacità viene segnalato, uno sotto no.
* **Dipendenze e note:**
  * Dipende da US-05 (capacità), US-08b (carico) e dalla PR [#190](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/190) per la parte sulla mappa.
  * **Decisione del PO del 06/12/2026** (sessione di lavoro sulla #193): le pratiche accettate si contano sul trimestre solare in corso. Il Banco deve vedere quante pratiche ogni candidato ha già in carico, cioè accettate nel trimestre e proposte ancora in attesa di risposta, solo come informazione: la scelta non viene mai impedita. La capacità di US-05 è fatta di fasce orarie e non di un numero di posti ([09-validazione-capacita-us-05.md](09-validazione-capacita-us-05.md)), quindi non c'è una soglia «capacità raggiunta»: i criteri 2 e 5 sono sostituiti dalla visualizzazione di fasce dichiarate, accettate nel trimestre e proposte in attesa.

### US-32: Verifica in due passaggi per Banco e Amministratore
* **ID:** US-32 | **Epic:** EPIC-01 (proposta) | **Priorità:** Media | **Issue:** [#194](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/194)
* **Stakeholder Principale:** Amministratore Account, Operatore Banco
* **Descrizione:** Come **Amministratore Account o Operatore del Banco**, voglio **accedere con un secondo fattore oltre alla password**, in modo che **una password rubata non basti per entrare negli account che vedono i dati di tutte le OPT e di tutti gli operatori**.
* **Criteri di Accettazione:**
  1. Banco e Amministratore, dopo la password, inseriscono un codice a 6 cifre da un'app di autenticazione (TOTP) prima di entrare nella loro area.
  2. Al primo accesso il sistema mostra il QR da registrare e chiede un codice di conferma. Il segreto è salvato cifrato e non compare nei log.
  3. Dei codici di recupero monouso permettono di entrare se si perde il telefono. L'Amministratore può azzerare il secondo fattore di un altro account, e l'operazione resta nell'audit.
  4. Dopo 5 codici sbagliati l'accesso viene bloccato per un periodo di tempo.
  5. OPT e operatori possono attivarla dal proprio profilo, senza obbligo.
  6. Test: accesso negato senza codice valido, accesso con codice valido, blocco dopo i tentativi.
* **Dipendenze e note:**
  * Collegata a [#170](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/170) (GDPR) e [#176](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/176) (hardening di sessione).
  * Da decidere: TOTP con app (proposta) oppure codice via email, che dipende da [#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169).
  * Gli account demo restano senza secondo fattore, per non complicare la demo (ADR-005).
* **Definition of Ready non ancora soddisfatta:** Dimensione adatta a un'iterazione. (valutare se dividerla: obbligatoria per Banco e Amministratore, facoltativa per gli altri) Informazioni sufficienti per la stima.

### US-33: Export CSV degli elenchi del Banco
* **ID:** US-33 | **Epic:** EPIC-06 (proposta) | **Priorità:** Bassa | **Issue:** [#195](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/195)
* **Stakeholder Principale:** Operatore Banco
* **Descrizione:** Come **Operatore del Banco**, voglio **scaricare in CSV gli elenchi che consulto (pratiche, offerta delle OPT, stato delle schede trimestrali)**, in modo da **lavorarci in Excel e allegarli ai miei report senza ricopiarli a mano**.
* **Criteri di Accettazione:**
  1. Le pagine elenco pratiche del Banco, offerta delle OPT e schede trimestrali hanno un pulsante "Scarica CSV" che esporta le righe con i filtri applicati in quel momento.
  2. Il CSV è UTF-8 con BOM, separato da `;`, come quello di US-17, così Excel lo apre bene.
  3. Le celle che iniziano con `=`, `+`, `-` o `@` sono neutralizzate (formula injection), riusando la logica di `QuarterlySummaryCsv` se esiste.
  4. Nel file ci sono solo i dati che il Banco vede già a schermo: niente dati dell'assistito (QS-03), niente dati delle bozze delle schede (QS-04).
  5. Test: l'export rispetta i filtri e una cella con `=` viene neutralizzata.
* **Dipendenze e note:**
  * Riusa il formato di US-17 (`QuarterlySummaryCsv`).
  * Da decidere quali elenchi servono davvero al Banco: la proposta parte dai tre indicati.
* **Definition of Ready non ancora soddisfatta:** Informazioni sufficienti per la stima. (elenchi da confermare)
* **Stato (05/12/2026):** realizzata sui tre elenchi proposti, più le richieste chiuse che continuano la coda. Dettagli e scelte in [28-us-33-export-csv-elenchi.md](../sviluppo/28-us-33-export-csv-elenchi.md); gli elenchi restano da confermare con il PO.

### US-34: Modifica dell’anagrafica proposta dall’OPT con approvazione
* **ID:** US-34 | **Epic:** EPIC-01 (proposta) | **Priorità:** Bassa | **Issue:** [#196](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/196)
* **Stakeholder Principale:** Operatore OPT
* **Descrizione:** Come **OPT**, voglio **proporre io le modifiche alla mia anagrafica (indirizzo, referente, contatti)** e farle approvare dal Banco, in modo da **tenere i dati aggiornati senza chiedere ogni volta all'Amministratore Account**.
* **Criteri di Accettazione:**
  1. Dalla propria area l'OPT apre "La mia anagrafica" e propone modifiche a indirizzo, referente e contatti. Ragione sociale, codice fiscale e comune restano modificabili solo dall'Amministratore.
  2. La modifica proposta non cambia i dati finché il Banco o l'Amministratore non la approva. Fino ad allora l'OPT la vede "in attesa".
  3. Chi approva vede il confronto tra valore attuale e valore proposto, e può approvare o rifiutare con un motivo.
  4. Approvazione e rifiuto restano tracciati: chi, quando, cosa è cambiato (QS-02).
  5. Test: una modifica in attesa non cambia l'anagrafica, una approvata sì, un'OPT non può proporre modifiche a un'altra OPT.
* **Dipendenze e note:**
  * Tocca il modulo `organizations` (anagrafica) e `identity` (ruoli).
  * Da decidere chi approva: Banco o Amministratore Account.
  * Si collega ai diritti degli interessati, in particolare la rettifica ([#175](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/175)).
* **Definition of Ready non ancora soddisfatta:** Informazioni sufficienti per la stima. (chi approva)

### US-35: Pagina del registro attività per Banco e Amministratore
- **ID:** US-35 | **Epic:** EPIC-06 (proposta) | **Priorità:** Bassa | **Issue:** [#197](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/197)
- **Stakeholder Principale:** Amministratore Account, Operatore Banco
- **Descrizione:** Come **Amministratore Account o Operatore del Banco**, voglio **una pagina con il registro attività (chi ha fatto cosa e quando)**, in modo da **ricostruire cosa è successo a una pratica o a un account senza leggere i log del server**.
- **Criteri di Accettazione:**
  1. Gli eventi oggi scritti solo nel log (pratiche, account, OPT) vengono salvati anche in una tabella di audit: tipo di evento, autore, data, identificativo dell'oggetto.
  2. Banco e Amministratore hanno la pagina "Registro attività", paginata, filtrabile per tipo di evento e per periodo. Ognuno vede solo gli eventi del proprio ambito.
  3. Gli eventi non contengono dati dell'assistito (QS-03) né password, token o link di reset.
  4. Gli eventi non si modificano né si cancellano dall'interfaccia. Per quanto tempo conservarli lo decide la regola di conservazione dei dati ([#173](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/173)).
  5. Test: un'operazione su una pratica produce l'evento, e un ruolo senza permesso non vede la pagina.
- **Dipendenze e note:**
  - Collegata a [#159](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/159) (log applicativo), [#173](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/173) (conservazione dei dati) e [#176](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/176) (dati sensibili nei log).
  - Da decidere se basta lo storico delle pratiche o servono anche gli eventi di account e OPT. La proposta è di partire dalle pratiche.
- **Definition of Ready non ancora soddisfatta:** Dimensione adatta a un'iterazione. (se servono tutti e tre gli ambiti, dividerla) Informazioni sufficienti per la stima.
- **Stato:** realizzata con il modulo `picus.audit` su tutti e tre gli ambiti (pratiche per il Banco, account e OPT per l'Amministratore Account) e pagina `/banco/activity` e `/admin/activity` ("Registro attività"). L'aggancio `AuditRetentionService.purgeOlderThan` è predisposto per [#173](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/173) (pulizia automatica non ancora attiva).

## Sintesi del Product Backlog

* **Totale User Story:** 29 (7 aggiunte il 30/11, da US-29 a US-35; le altre 22 sono 17 originali, di cui 16 modificate e solo US-13 invariata, più 5 nuove: US-19, US-21, US-23, US-24 e US-08b. US-08 è stata divisa in US-08a e US-08b. US-10, US-22 e US-25 eliminate)
* **Distribuzione Priorità:**
  * **Alta (15):** US-02, US-03, US-04, US-05, US-07, US-08a, US-08b, US-09, US-11, US-12, US-14, US-15, US-19, US-23, US-29
  * **Media (10):** US-01, US-06, US-13, US-16, US-17, US-21, US-24, US-30, US-31, US-32
  * **Bassa (4):** US-18, US-33, US-34, US-35
* **MVP:** 6 storie (US-02, US-03, US-07, US-23, US-09, US-11), decisione del PO dell'11/11 da validare, vedi [07-mvp.md](07-mvp.md). Le storie di priorità Alta fuori dall'MVP sono 9.
