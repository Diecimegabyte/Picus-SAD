# PICUS - Open Questions Log (S1)

> **Versione 0.2 del 3/11/2026** · Stato: **esiti del Refinement del 4/11 recepiti**, decisioni del team da validare con il committente · Fonti: appunti della lezione, `PICUS.pdf`, risposte del committente (seconda tornata), readme S1.

Aggiornato al 3 novembre 2026, dopo la seconda tornata di risposte del committente. Raccoglie le domande ancora aperte, le contraddizioni tra le fonti e le decisioni già chiarite. Serve per la review del 5 novembre.

**Fonti usate:** appunti della lezione, `PICUS.pdf`, "Risposte del cliente (seconda tornata)", `readme.md` di S1. Il PDF `01-richieste_informali` non è stato consultato.

**Come si usa (Scrum):** ogni domanda ha una **ipotesi di lavoro**, così il backlog va avanti senza aspettare. Ogni domanda ha uno stato (Aperta, In attesa, Chiusa) e viene rivista in Backlog Refinement. Quando arriva la risposta, la domanda si chiude e si aggiornano le storie e gli scenari collegati.

---

## 1. Da portare alla review (priorità alta)

Sono le domande che cambiano il backlog, l'MVP o il ciclo di vita della richiesta.

| ID | Domanda | Perché conta | Ipotesi di lavoro | A chi |
| --- | --- | --- | --- | --- |
| OQ-01 | Gli operatori esterni di un'OPT (tipo 3) non hanno account, ma il contatto avviene con "notifica nell'app". Come vengono contattati e come rispondono alla proposta di appuntamento? | Contraddizione nel PDF. Decide se la risposta del candidato passa dall'app o dall'OPT. | Contatto tramite l'OPT, con telefono ed email in anagrafica. Risposta registrata dall'Operatore Banco. | Committente |
| OQ-02 | **Chiusa dalla scelta del team (4/11), da validare.** Nel ciclo sequenziale esiste un tempo massimo di risposta dopo cui si passa al successivo? | Il committente parla solo di rifiuto. Le lezioni escludevano SLA rigidi. | Nessun timeout né passaggio automatico: si passa al successivo solo dopo un rifiuto esplicito. | Committente / docente |
| OQ-03 | Il Banco può scavalcare l'ordine dei candidati suggerito dal sistema? Serve motivare e tracciare la scelta? | Il PDF dice che la scelta è del Banco. Cambia log e audit. | Sì, può scavalcare. La motivazione è facoltativa nel MVP. | Committente |
| OQ-04 | Qual è il canale di notifica verso le OPT: in-app, SMS o email? Il PDF parla di notifica in app per gli operatori. Dalla lezione era SMS/email. | Se la Web App non è nativa, una notifica in-app non raggiunge chi non la apre. Mette a rischio la prova di lettura. | Notifica in-app più email di avviso. Da confermare. | Committente |
| OQ-05 | Come si creano gli account? L'import CSV da SAP include anche gli operatori? Come si inviano le credenziali fuori dall'app? | Definisce le storie su import e ruolo Amministratore Account. | Import CSV per OPT e operatori. Credenziali inviate dall'Amministratore. Cambio password al primo accesso. | Docente / committente |
| OQ-06 | Quali campi contiene la scheda trimestrale? Dati anagrafici dell'operatore (nome, codice fiscale) o solo aggregati? Quali sono le categorie dei destinatari della "scheda operatore inviata in precedenza"? | Decide il modello dati, la privacy e la fedeltà dell'export. Il documento citato va recuperato. | Solo conteggi aggregati per categoria. Anagrafica minima dell'operatore. | Committente |
| OQ-07 | Come funziona la "capacità di erogazione" dell'OPT (dato obbligatorio)? Giorni e fasce orarie ricorrenti, o disponibilità per singola misura? Con quale frequenza si aggiorna? | Nuovo requisito: influenza catalogo, matching e carico sull'OPT. | Fasce settimanali ricorrenti per misura, modificabili in qualsiasi momento. | Committente |
| OQ-08 | Come si calcola la distanza tra comuni ("stesso comune, poi confinanti")? Chi mantiene la tabella delle adiacenze? | Senza questo dato il suggerimento dell'ordine non può funzionare. | Tabella di adiacenza dei comuni caricata una tantum dal Banco, da fonte ISTAT. | Team / committente |
| OQ-21 | Le OPT possono modificare in autonomia le proprie misure erogate e la capacità di erogazione, oppure il controllo deve restare centralizzato presso l'Operatore del Banco? | Decide chi mantiene aggiornati i dati su cui si basa il suggerimento dei candidati e quanto carico ricade sul Banco (US-05, criterio 3). | L'OPT modifica in autonomia, in qualsiasi momento (coerente con US-05, criterio 3). Il Banco consulta. | Committente |

## 2. Altre domande aperte (priorità media o bassa)

| ID | Domanda | Priorità | Ipotesi di lavoro |
| --- | --- | --- | --- |
| OQ-09 | **Chiusa dalla scelta del team (Refinement 4/11), da validare.** Gli erogatori esterni (es. centri antiviolenza) sono un quinto tipo di operatore o rientrano nel tipo 3? | Media | Non li consideriamo: US-25 è stata eliminata. Resta da chiedere al committente se esistono. |
| OQ-10 | Il Centro PICUS in remoto (fallback) può coprire qualsiasi misura o solo alcune, per esempio quelle degli psicologi? Ha un limite di capacità? | Media | Solo le misure per cui ha personale. |
| OQ-11 | Il rifiuto finale della richiesta richiede un motivo? Come viene comunicato all'OPT richiedente? | Media | Motivo obbligatorio in forma sintetica, notifica nello stesso canale delle altre comunicazioni. |
| OQ-12 | Come si definiscono i gruppi di destinatari (OPT e operatori): per tipologia, per territorio, manualmente? Sono persistenti o creati di volta in volta? Sono previste esclusioni? | Media | Gruppi manuali salvati, con filtro per tipologia e territorio. |
| OQ-13 | La conferma di lettura è "di vitale importanza" per le scadenze ministeriali. Servono elenco dei non lettori, sollecito automatico e notifica persistente? | Media | Sì: elenco dei non lettori e notifica persistente fino alla lettura. Sollecito manuale. |
| OQ-14 | Come entra nell'app il dato di Sezione 1 dell'OPT (persone accompagnate, per categoria)? È inserito a mano o derivato dalle richieste tracciate? | Media | Inserito a mano per ora, con possibile derivazione dalle richieste. |
| OQ-15 | Formato e accesso del Portale Ministero: SPID, campi richiesti, scadenze trimestrali. Il Banco ha bisogno di un export CSV, Excel o solo di una vista? | Media | Export CSV più vista stampabile, compilazione manuale sul portale. |
| OQ-16 | Per quanto tempo si conservano i dati personali e contrattuali degli operatori? Il readme cita "obblighi quinquennali" senza fonte. | Media | Da verificare. Non assumere i cinque anni. |
| OQ-17 | **Chiusa dalla scelta del team, da validare.** Chi gestisce giorno, data e ora dell'appuntamento? Il committente non ne ha parlato. | Bassa | Non il sistema: li concordano direttamente operatori (interni ed esterni) e OPT. PICUS fa da tramite e registra solo l'accettazione. |
| OQ-18 | Come funziona la FIFO tra richieste? Esistono eccezioni per urgenza? | Bassa | FIFO stretta senza priorità, come detto dal docente. |
| OQ-19 | **Chiusa dalla scelta del team (Refinement 4/11), da validare.** Esiste lo stato *Annullata*? Quali stati vede l'OPT? | Media | Non esiste *Annullata*. L'OPT vede lo stato, anche intermedio (decisione del Refinement). Stati proposti da noi: *In coda*, *In attesa di risposta*, *Accettata*, *Rifiutata dal Banco*. Una richiesta rifiutata si chiude e se ne invia una nuova. |
| OQ-20 | Quali sono i volumi e gli orari reali: utenti attivi contemporanei alla scadenza trimestrale, orario di servizio, fermo tollerato, conservazione dei dati? | Media | Usare le soglie dei Quality Scenarios (100 utenti contemporanei, 99,5% in orario di lavoro) come ipotesi. |

---

## 3. Contraddizioni tra le fonti

| # | Argomento | Fonte A | Fonte B | Come procedere |
| --- | --- | --- | --- | --- |
| C1 | Numero di OPT | Lezione: ~450 | `PICUS.pdf` e readme: ~200 | Usare ~450 per i volumi (dopo la correzione del docente). Chiedere conferma. |
| C2 | Numero di misure | Lezione: 11 standardizzate | Readme: 12 | Usare 11, catalogo configurabile. |
| C3 | Chi compila la scheda | Lezione: ~26-30 interni | PDF: interni ed esterni pagati dal Banco | Vale il PDF. Il totale va confermato. |
| C4 | Matching | Lezione: nessun vincolo geografico, decide l'umano | PDF: criteri ordinati con prossimità, ma la scelta resta del Banco | Il sistema suggerisce, il Banco decide. |
| C5 | Canale di contatto | Lezione: SMS o email | PDF: notifica nell'app | Domanda OQ-04. |
| C6 | Operatori tipo 3 | PDF: nessun account | PDF: contatto con notifica nell'app | Domanda OQ-01. |

## 4. Decisioni già chiarite (seconda tornata)

| Tema | Decisione |
| --- | --- |
| Tipi di operatore | Quattro: interno pagato dal Banco, esterno sul territorio pagato dal Banco, esterno messo a disposizione da un'OPT, volontari e personale OPT (non operatori del programma). |
| Modello dati dell'operatore | Distinguere la tipologia (interno, esterno del Banco, esterno di OPT) e, per il tipo 3, l'OPT di appartenenza. Volontari e personale OPT non sono utenti né entità del sistema. |
| Account | Solo gli operatori pagati dal Banco, perché devono inserire la scheda trimestrale. |
| Scheda trimestrale | Compilata dagli operatori pagati dal Banco. Volontari e personale OPT compaiono solo nei dati quantitativi di Sezione 1 dell'OPT. |
| Contatto operatori | Notifica nell'app. Telefono ed email nel profilo. Per i volontari il contatto passa dall'OPT. |
| Destinatari delle comunicazioni | Tutte le OPT, un gruppo di OPT, tutti gli operatori, un gruppo di operatori. Stesso canale per i promemoria di scadenza della scheda. |
| Dati dell'OPT per le misure | Numero di persone per categoria e capacità di erogazione (obbligatoria). |
| Assegnazione | Ordine: misura erogata, prossimità, operatori prima delle OPT, minor carico, Centro PICUS in remoto, rifiuto. Un candidato per volta. Il sistema suggerisce, il Banco decide. |
| Psicologi online | Due psicologi interni presidiano il Centro PICUS. |
| **Decisioni del team del 4/11 (da validare)** | Nessun passaggio automatico per mancata risposta: si passa al successivo solo dopo un rifiuto. Il rifiuto del Banco chiude la richiesta e l'OPT ne invia una nuova. Giorno, data e ora dell'appuntamento non sono gestiti dal sistema: PICUS fa da tramite e li concordano operatori (interni ed esterni) e OPT. Il conteggio degli appuntamenti assegnati nasce dall'accettazione registrata. Epic Catalogo (una sola storia) accorpata nella prima Epic: le Epic passano da 7 a 6. |
| **Esiti del Refinement del 4/11 (da validare)** | US-08 divisa in US-08a (misura e prossimità) e US-08b (operatori del programma, carico, Centro PICUS). US-09 non divisa. L'OPT può vedere anche lo stato intermedio della richiesta (gli stati sono una nostra proposta). Gli appuntamenti sono organizzati dalle OPT stesse fuori dal sistema, anche quelli degli operatori interni. Gli erogatori esterni non vengono considerati: US-25 eliminata. Definition of Ready e ordine del backlog approvati. Il backlog del repository passa a 22 storie: eliminate US-10 e US-22 (calendario e registrazione degli appuntamenti), oltre a US-25. |

## 5. Prossimi passi (Scrum)

1. **Backlog Refinement (4 novembre):** il gruppo valuta le ipotesi di lavoro delle domande ad alta priorità e le conferma o le corregge.
2. **Aggiornare gli artefatti** che dipendono dalle decisioni chiarite: context diagram, as-is/to-be, storie su account, comunicazioni e assegnazione, QS-06 e MVP.
3. **Inviare le domande ancora aperte al committente** (OQ-01...OQ-08) in un unico messaggio, dopo la review. Per OQ-01 e OQ-04 conviene chiedere conferma prima del 5 novembre, se c'è tempo.
4. **Sprint Review (5 novembre):** presentare questa lista come prova del ragionamento, con le ipotesi di lavoro per ciascuna.
