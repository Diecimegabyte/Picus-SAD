# PICUS - Open Questions Log (S1)

> **Versione 0.5 del 24/11/2026** · Stato: **esiti del Refinement del 4/11 e richieste informali (PDF 01) recepiti**, decisioni del team e del PO da validare con il committente · Fonti: appunti della lezione, `PICUS.pdf`, risposte del committente (seconda tornata), readme S1, PDF 01 delle richieste informali del committente.

> **Revisione del 24 novembre 2026 (v0.5):** OQ-01 integrata con la decisione del PO del 24/11 sugli operatori di tipo 3 (da validare con il committente).
>
> **Revisione del 13 novembre 2026 (v0.4):** OQ-04 e C5 chiuse dalla decisione del PO del 13/11, da validare con il committente (canale solo interno alla Web App); OQ-01 precisata sul canale interno.

Aggiornato al 13 novembre 2026, dopo la seconda tornata di risposte del committente e la lettura del PDF 01. Raccoglie le domande ancora aperte, le contraddizioni tra le fonti e le decisioni già chiarite. Era pensato per la review del 5 novembre; ora serve a preparare le domande da riproporre al committente (in particolare OQ-17, OQ-19 e OQ-06, C7-C10).

**Fonti usate:** appunti della lezione, `PICUS.pdf`, "Risposte del cliente (seconda tornata)", `readme.md` di S1 e il PDF `01-richieste_informali` del committente (nel seguito PDF 01, consultato l'11/11, vedi le contraddizioni C7-C10), più le slide della docente sull'ADD per il numero di OPT.

**Come si usa (Scrum):** ogni domanda ha una **ipotesi di lavoro**, così il backlog va avanti senza aspettare. Ogni domanda ha uno stato (Aperta, In attesa, Chiusa) e viene rivista in Backlog Refinement. Quando arriva la risposta, la domanda si chiude e si aggiornano le storie e gli scenari collegati.

---

Per il riscontro sulle decisioni del 4/11 e sulle evidenze disponibili della Review S1 vedi [registro S2-04](../reviews/S1-feedback-review.md).

## 1. Da portare alla review (priorità alta)

Sono le domande che cambiano il backlog, l'MVP o il ciclo di vita della richiesta.

| ID | Domanda | Perché conta | Ipotesi di lavoro | A chi |
| --- | --- | --- | --- | --- |
| OQ-01 | Gli operatori esterni di un'OPT (tipo 3) non hanno account, ma il contatto avviene con "notifica nell'app". Come vengono contattati e come rispondono alla proposta di appuntamento? | Contraddizione nel PDF. Decide se la risposta del candidato passa dall'app o dall'OPT. | Per il tipo 3 senza account, il contatto tramite l’OPT (telefono o email in anagrafica) resta un’ipotesi. Il canale interno OQ-04 non raggiunge chi non ha un account. Il committente deve ancora confermare come viene raccolta la risposta del tipo 3. **Decisione del PO del 18/11/2026:** OPT erogatrici e Operatori pagati dal Banco rispondono dal proprio account; il Banco registra solo per il Centro PICUS. **Decisione del PO del 24/11/2026, da validare con il committente:** la proposta al tipo 3 arriva all'OPT di appartenenza, che lo contatta fuori da PICUS e risponde dal proprio account; le OPT non hanno operatori a distanza (il tipo 3 è sempre in presenza). Guida: [21-us-06-profilazione-operatori.md](../sviluppo/21-us-06-profilazione-operatori.md). | Committente |
| OQ-02 | **Chiusa dalla scelta del team (4/11), da validare.** Nel ciclo sequenziale esiste un tempo massimo di risposta dopo cui si passa al successivo? | Il committente parla solo di rifiuto. Le lezioni escludevano SLA rigidi. | Nessun timeout né passaggio automatico: si passa al successivo solo dopo un rifiuto esplicito. | Committente / docente |
| OQ-03 | Il Banco può scavalcare l'ordine dei candidati suggerito dal sistema? Serve motivare e tracciare la scelta? | Il PDF dice che la scelta è del Banco. Cambia log e audit. | Sì, può scavalcare. La motivazione è facoltativa nel MVP. | Committente |
| OQ-04 | Qual è il canale di notifica verso le OPT: in-app, SMS o email? Il PDF parla di notifica in app per gli operatori. Dalla lezione era SMS/email. | Se la Web App non è nativa, una notifica in-app non raggiunge chi non la apre. Mette a rischio la prova di lettura. **Chiusa dalla decisione del PO del 13/11, da validare con il committente:** canale solo interno alla Web App (area notifiche, non letti, evidenza al login), nessun SMS, email o push. | Committente |
| OQ-05 | Come si creano gli account? L'import CSV da SAP include anche gli operatori? Come si inviano le credenziali fuori dall'app? | Definisce le storie su import e ruolo Amministratore Account. | Import CSV per OPT e operatori. Credenziali inviate dall'Amministratore. Cambio password al primo accesso. | Docente / committente |
| OQ-06 | Quali campi contiene la scheda trimestrale? Quali sono le categorie dei destinatari della "scheda operatore inviata in precedenza"? **Risposta parziale dalla fonte, in attesa di validazione:** il PDF 01 (Appendice B) indica come contenuto iniziale: dati anagrafici (nome, cognome, luogo e data di nascita, codice fiscale), tipologia di operatore, tipologia contrattuale, area o livello, costo orario lordo, ore prestate e trimestre, destinatari aggregati (nuclei e destinatari finali per genere, età e categorie sovrapponibili), rete dei servizi e firma dell'operatore. | Decide il modello dati, la privacy e la fedeltà dell'export. Il PDF 01 dice che le categorie sono il contenuto "attualmente noto" e vanno validate. Mancano ancora le categorie di interesse dei destinatari. | I campi dell'Appendice B (Fonte) sono il contenuto della scheda: l'anagrafica dell'operatore non è minima (comprende codice fiscale e luogo e data di nascita) e i destinatari restano solo conteggi aggregati per categoria. Da validare con il committente. | Committente |
| OQ-07 | Come funziona la "capacità di erogazione" dell'OPT (dato obbligatorio)? Giorni e fasce orarie ricorrenti, o disponibilità per singola misura? Con quale frequenza si aggiorna? | Nuovo requisito: influenza catalogo, matching e carico sull'OPT. | **Decisione del PO del 16/11/2026 ([#80](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/80#issuecomment-6918842021)):** fasce orarie precise (es. 08:00–17:00) impostate dall'OPT, anche più di una nello stesso giorno (precisazione del 17/11), al posto delle etichette `MATTINA`/`POMERIGGIO` implementate nella PR #79, da adeguare (#98). Almeno una fascia per misura resta obbligatoria. Ricorrenza settimanale per misura e rimozione senza calendario di sospensioni restano ipotesi. [Registro della decisione](09-validazione-capacita-us-05.md#registro-della-decisione). | Committente |
| OQ-08 | Come si calcola la distanza tra comuni ("stesso comune, poi confinanti")? Chi mantiene la tabella delle adiacenze? | Senza questo dato il suggerimento dell'ordine non può funzionare. | Tabella di adiacenza dei comuni caricata una tantum dal Banco, da fonte ISTAT. **Soluzione implementata (US-08a):** adiacenze ISTAT 2026 da `geo/comuni-confinanti.csv` (generato da `tools/mappa/genera-mappa.mjs`), confrontate per codice ISTAT. La tabella caricata dal Banco da fonte ISTAT resta l'evoluzione proposta, da decidere con il PO. | Team / committente |
| OQ-21 | Le OPT possono modificare in autonomia le proprie misure erogate e la capacità di erogazione, oppure il controllo deve restare centralizzato presso l'Operatore del Banco? | Decide chi mantiene aggiornati i dati su cui si basa il suggerimento dei candidati e quanto carico ricade sul Banco (US-05, criterio 3). | **Decisione del PO del 18/11/2026:** l'OPT modifica in autonomia, in qualsiasi momento e senza approvazione del Banco (US-05, criterio 3). Il Banco consulta in sola lettura. [Registro](09-validazione-capacita-us-05.md#registro-della-decisione). | Committente |

## 2. Altre domande aperte (priorità media o bassa)

| ID | Domanda | Priorità | Ipotesi di lavoro |
| --- | --- | --- | --- |
| OQ-09 | **Chiusa dalla scelta del team (Refinement 4/11), da validare.** Gli erogatori fuori programma (es. centri antiviolenza) sono un quinto tipo di operatore o rientrano nel tipo 3? | Media | La baseline esclude questi soggetti. US-25 è stata eliminata. Resta da chiedere al committente se vanno inclusi. Gli operatori sul territorio pagati dal Banco appartengono al programma. |
| OQ-10 | Il Centro PICUS in remoto (fallback) può coprire qualsiasi misura o solo alcune, per esempio quelle degli psicologi? Ha un limite di capacità? | Media | Solo le misure per cui ha personale. |
| OQ-11 | Il rifiuto finale della richiesta richiede un motivo? Come viene comunicato all'OPT richiedente? | Media | **Decisione del PO del 18/11/2026:** motivo facoltativo in forma sintetica; se presente è visibile all'OPT, notifica nello stesso canale delle altre comunicazioni. |
| OQ-12 | Come si definiscono i gruppi di destinatari (OPT e operatori): per tipologia, per territorio, manualmente? Sono persistenti o creati di volta in volta? Sono previste esclusioni? | Media | Gruppi manuali salvati, con filtro per tipologia e territorio. |
| OQ-13 | La conferma di lettura è "di vitale importanza" per le scadenze ministeriali. Servono elenco dei non lettori, sollecito automatico e notifica persistente? | Media | Sì: elenco dei non lettori e notifica persistente fino alla lettura. Sollecito manuale. |
| OQ-14 | Come entra nell'app il dato di Sezione 1 dell'OPT (persone accompagnate, per categoria)? È inserito a mano o derivato dalle richieste tracciate? | Media | Inserito a mano per ora, con possibile derivazione dalle richieste. |
| OQ-15 | Formato e accesso del Portale Ministero: SPID, campi richiesti, scadenze trimestrali. Il Banco ha bisogno di un export CSV, Excel o solo di una vista? | Media | Export CSV più vista stampabile, compilazione manuale sul portale. |
| OQ-16 | Per quanto tempo si conservano i dati personali e contrattuali degli operatori? Il readme cita "obblighi quinquennali" senza fonte. Il PDF 01 (§7) rimanda al responsabile privacy (C10). | Media | Da verificare con il committente e il responsabile privacy. Non assumere i cinque anni. |
| OQ-17 | **Riaperta l'11/11 dopo il PDF 01 (C7).** Chi gestisce giorno, data e ora dell'appuntamento? Il PDF 01 (§5.3) prevede che l'operatore confermi l'appuntamento e che l'OPT riceva dal Banco data, luogo, orario e referente (in presenza) o data, orario e collegamento alla videochiamata (a distanza). | Alta | Aperta. Ipotesi di lavoro, che resta la scelta del team del 4/11 e non è ribaltata: non il sistema, ma operatori (interni ed esterni) e OPT; PICUS fa da tramite e registra solo l'accettazione. Da riproporre al committente con priorità alta. La visualizzazione dell’erogatore finale (PR #114) non risolve la gestione dell’appuntamento. |
| OQ-18 | Come funziona la FIFO tra richieste? Esistono eccezioni per urgenza? | Bassa | FIFO stretta senza priorità, come detto dal docente. |
| OQ-19 | **Chiusa dalla scelta del team (Refinement 4/11), da validare; stati ridefiniti dal PO l'11/11.** Esiste lo stato *Annullata*? Quali stati vede l'OPT? | Media | Non esiste *Annullata*. L'OPT vede lo stato, anche intermedio (decisione del Refinement). Quattro stati, decisione del PO dell'11/11 da validare con il gruppo e il committente: *Inviata*, *In lavorazione*, *Accettata*, *Rifiutata* (al posto di *In coda*, *In attesa di risposta*, *Accettata*, *Rifiutata dal Banco*). I rifiuti intermedi dei candidati non cambiano lo stato. Una richiesta rifiutata si chiude e se ne invia una nuova. Il PDF 01 (§5.3) suggerisce invece *In programmazione*, *Completata*, *Annullata*, *Rifiutata*: contraddizione C8, domanda da riproporre al committente. |
| OQ-20 | Quali sono i volumi e gli orari reali: utenti attivi contemporanei alla scadenza trimestrale, orario di servizio, fermo tollerato, conservazione dei dati? | Media | Usare le soglie di [QS-06](../quality-scenarios/QS-06-carico-trimestrale.md) come ipotesi di carico. Per [QS-07](../quality-scenarios/QS-07-disponibilita.md) confermare finestra critica e tempi di ripristino con il committente, a partire da C9. |
| OQ-22 | é necessario permettere anche il recupero dell'username oltre alla password | è possibile solo recuperare la password al momento. |

---

## 3. Contraddizioni tra le fonti

| # | Argomento | Fonte A | Fonte B | Come procedere |
| --- | --- | --- | --- | --- |
| C1 | Numero di OPT | Lezione: ~450 | `PICUS.pdf`, readme, PDF 01 (§2 e §6, ~200 OPT in ~200 comuni) e slide della docente sull'ADD: ~200 | Aperta. Usare ~450 per i volumi (dopo la correzione del docente). Chiedere conferma. |
| C2 | Numero di misure | Lezione: 11 standardizzate | Readme e PDF 01: 12 | Spiegata dal PDF 01 (Appendice A): le "dodici misure" contano anche la voce *Altro*, quindi coincidono con 11 + Altro. Usare 11 più *Altro*, catalogo configurabile. Da validare. |
| C3 | Chi compila la scheda | Lezione: ~26-30 interni | PDF: interni ed esterni pagati dal Banco | Vale il PDF. Il totale va confermato. |
| C4 | Matching | Lezione: nessun vincolo geografico, decide l'umano | PDF: criteri ordinati con prossimità, ma la scelta resta del Banco | Il sistema suggerisce, il Banco decide. |
| C5 | Canale di contatto | Lezione: SMS o email | PDF: notifica nell'app | **Chiusa dalla decisione del PO del 13/11, da validare con il committente:** canale solo interno alla Web App, nessun SMS, email o push (vedi OQ-04). |
| C6 | Operatori tipo 3 | PDF: nessun account | PDF: contatto con notifica nell'app | Domanda OQ-01. |
| C7 | Appuntamenti | PDF 01 (§5.3): l'operatore conferma l'appuntamento e servono data, luogo, orario e referente (o collegamento alla videochiamata) | Team (4/11): giorno, data e ora fuori dal sistema, PICUS registra solo l'accettazione | La decisione del team non è ribaltata. OQ-17 riaperta con priorità alta, da riproporre al committente. |
| C8 | Stati della richiesta | PDF 01 (§5.3): *In programmazione*, *Completata*, *Annullata*, *Rifiutata* | Team: quattro stati proposti, senza *Annullata* né *Completata* (vedi OQ-19 e la decisione del PO dell'11/11) | Domanda OQ-19 da riproporre al committente. Il PDF 01 ammette un ciclo di vita più preciso, purché comprensibile. |
| C9 | Fermo tollerato | PDF 01 (§7): fermo di alcune ore o, eccezionalmente, di un paio di giorni | Precedenti ipotesi di QS-07: disponibilità ≥ 99,5% in orario di lavoro, ripristino sotto i 15 minuti | Le soglie sono state rimosse da QS-07 (decisione K4 nei [driver architetturali](../architecture/01-driver-architetturali.md)). I tempi precisi restano aperti in OQ-20. |
| C10 | Responsabile privacy | PDF 01 (§7): tempi e regole di conservazione da definire con il responsabile privacy | Lezione e US-16: il "Responsabile Privacy" non è un attore del sistema | Non è un utente di PICUS, ma un interlocutore del committente per OQ-16. US-16 resta senza quel ruolo. |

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
| **Decisioni del PO dell'11/11 (da validare con il gruppo e il committente)** | Stati della richiesta ridotti a quattro: *Inviata* (creata dall'OPT, in coda), *In lavorazione* (presa in carico dal Banco, proposta ai candidati uno per volta, rifiuti intermedi non visibili all'OPT), *Accettata*, *Rifiutata* (chiusa dal Banco con motivazione). Nessuno stato *Annullata* o *Completata* e nessun timeout. L'MVP è ridotto a sei storie (US-02, US-03, US-07, US-23, US-09, US-11). |
| **Esiti del Refinement del 4/11 (da validare)** | US-08 divisa in US-08a (misura e prossimità) e US-08b (operatori del programma, carico, Centro PICUS). US-09 non divisa. L'OPT può vedere anche lo stato intermedio della richiesta (gli stati sono una nostra proposta). Gli appuntamenti sono organizzati dalle OPT stesse fuori dal sistema, anche quelli degli operatori interni. Gli erogatori esterni non vengono considerati: US-25 eliminata. Definition of Ready e ordine del backlog approvati. Il backlog del repository passa a 22 storie: eliminate US-10 e US-22 (calendario e registrazione degli appuntamenti), oltre a US-25. |

## 5. Prossimi passi (Scrum)

1. **Backlog Refinement (4 novembre):** il gruppo valuta le ipotesi di lavoro delle domande ad alta priorità e le conferma o le corregge.
2. **Aggiornare gli artefatti** che dipendono dalle decisioni chiarite: context diagram, as-is/to-be, storie su account, comunicazioni e assegnazione, QS-06 e MVP.
3. **Inviare le domande ancora aperte al committente** (OQ-01...OQ-08) in un unico messaggio, dopo la review. Per OQ-01 e OQ-04 conviene chiedere conferma prima del 5 novembre, se c'è tempo.
4. **Sprint Review (5 novembre):** presentare questa lista come prova del ragionamento, con le ipotesi di lavoro per ciascuna.
