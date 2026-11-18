# Attività 2 e 3: Processo Attuale (As-Is) e Processo Proposto (To-Be)

> **Versione 0.3 dell'11/11/2026** · Stato: **esiti del Refinement del 4/11 e richieste informali (PDF 01) recepiti**, decisioni del team e del PO da validare con il committente · Fonti: appunti della lezione, risposte del committente (seconda tornata), diagrammi Lucid, PDF 01 delle richieste informali del committente.

> **Revisione dell'11 novembre 2026 (v0.3):** diagrammi Mermaid al posto delle immagini rotte (as-is, to-be, rendicontazione, stato della richiesta); stati della richiesta ridotti a quattro (*Inviata*, *In lavorazione*, *Accettata*, *Rifiutata*) per decisione del PO; rimandi a C7 e C8; chiariti i due passaggi della richiesta (l'OPT richiedente la invia al Banco, il Banco la inoltra a un erogatore) e i due ruoli OPT richiedente e OPT erogatrice, senza cambi di perimetro.

> **Revisione del 3 novembre 2026:** riallineata agli appunti della lezione e alle risposte del committente (seconda tornata). I diagrammi ufficiali sono in Lucid. Le questioni aperte rimandano all'[Open Questions Log](06-open-questions-log.md) (`OQ-xx`). Le parti non confermate sono dichiarate come ipotesi.

## Diagrammi (Lucid)

| Diagramma | Contenuto | Link |
| --- | --- | --- |
| As-is e To-be della richiesta | Activity diagram con swimlane per Banco, OPT ed erogatore | [PICUS - Diagrammi di processo e stato](https://lucid.app/lucidchart/2dda8491-4172-4d64-a682-95d5ec98fada/edit) |
| Rendicontazione trimestrale | As-is e to-be della scheda trimestrale e dell'inserimento nel portale | [PICUS - Rendicontazione trimestrale](https://lucid.app/lucidchart/16e0fef9-d031-44a4-a2c7-fc6c1033da20/edit) |

> Il file Lucid e i PNG in `docs/Diagrams/` sono alla versione precedente al Refinement del 4/11; fa fede il diagramma in questa pagina. Nei diagrammi i passaggi in giallo e marcati "(da verificare)" sono **non verificati** con il committente.

### Processo attuale (as-is) della richiesta

```mermaid
flowchart LR
  subgraph OPTL["OPT richiedente"]
    A1(["Rileva il bisogno dell'assistito"]) --> A2["Lo comunica al Banco<br/>per telefono, messaggio o e-mail"]
    A9["Avvisa l'assistito"]
  end
  subgraph BAN["Banco"]
    B1["Consulta elenchi e fogli di calcolo<br/>e individua un erogatore vicino"] --> B2["Contatta l'erogatore"]
    B3{"Risposta positiva?"}
    B4["Concorda l'appuntamento<br/>e lo comunica all'OPT"]
  end
  subgraph ERO["Erogatore"]
    E1["Controlla la propria agenda e risponde"]
    E2(["Eroga la prestazione"])
  end
  A2 --> B1
  B2 --> E1 --> B3
  B3 -->|"no, passa a un altro erogatore"| B1
  B3 -->|"sì"| B4
  B4 --> A9
  B4 --> E2
```

### Processo proposto (to-be) della richiesta

```mermaid
flowchart LR
  subgraph OPTL["OPT richiedente"]
    A1(["Rileva il bisogno"]) --> A2["Invia la richiesta al Banco in PICUS<br/>misura e note, senza dati dell'assistito"]
    A9(["Vede stato ed esito<br/>e l’erogatore in caso di accettazione"])
  end
  subgraph BAN["Banco con PICUS"]
    B1["La richiesta entra in coda<br/>in ordine di arrivo"] --> B2["PICUS suggerisce i candidati in ordine"]
    B2 --> B3["Il Banco sceglie l'erogatore e gli inoltra<br/>la richiesta, uno per volta"]
    B5{"Altri candidati?"}
    B6["Centro PICUS in remoto"]
    B7{"Soluzione trovata?"}
    B8["Rifiuta la richiesta<br/>motivazione sintetica facoltativa"]
    B9["PICUS registra l’esito<br/>e notifica l’OPT richiedente"]
  end
  subgraph ERO["Erogatore (OPT erogatrice, operatore o Centro PICUS)"]
    E1["Riceve la proposta<br/>per il tipo 3 senza account<br/>canale da chiarire, OQ-01 (da verificare)"] --> E2{"Risposta del candidato<br/>dal proprio account o tramite Banco per il Centro PICUS"}
    E3(["Concorda giorno, data e ora<br/>direttamente con l'OPT richiedente<br/>fuori da PICUS"])
  end
  A2 --> B1
  B3 -->|"inoltra la proposta"| E1
  E2 -->|"sì"| B9
  E2 -->|"rifiuto esplicito"| B5
  B5 -->|"sì, prossimo candidato"| B3
  B5 -->|"no"| B6 --> B7
  B7 -->|"no"| B8 --> A9
  B7 -->|"sì"| B9
  B9 --> A9
  B9 --> E3
  classDef dv fill:#fff3c4,stroke:#b59b00,color:#000
  class E1 dv
```

### Rendicontazione trimestrale, as-is e to-be

```mermaid
flowchart TD
  subgraph ASIS["As-is"]
    R1["Gli operatori pagati dal Banco compilano la scheda<br/>e la inviano per e-mail, file, PDF o cartaceo"] --> R2["Il Banco sollecita per telefono chi è in ritardo"]
    R2 --> R3["Il Banco raccoglie le schede<br/>e le consolida in un foglio di calcolo"]
    R3 --> R4(["Riscrive a mano i dati sul portale del Ministero"])
    R5["Le OPT comunicano i dati di Sezione 1<br/>modalità non nota (da verificare, OQ-14)"] --> R3
  end
  classDef dv fill:#fff3c4,stroke:#b59b00,color:#000
  class R5 dv
```

```mermaid
flowchart TD
  subgraph TOBE["To-be"]
    T1["Il Banco invia il promemoria di scadenza<br/>con il modulo comunicazioni"] --> T2["Gli operatori pagati dal Banco<br/>compilano la scheda nel sistema"]
    T1 --> T3["Le OPT inseriscono i dati di Sezione 1<br/>e la capacità di erogazione (da verificare, OQ-14)"]
    T2 --> T4["Il Banco vede lo stato di consegna<br/>e sollecita via comunicazioni chi è in ritardo"]
    T3 --> T4
    T4 --> T5["Il sistema produce il riepilogo consolidato"]
    T5 --> T6(["Il Banco inserisce a mano i dati<br/>nel portale del Ministero"])
  end
  classDef dv fill:#fff3c4,stroke:#b59b00,color:#000
  class T3 dv
```

---

# Attività 2: Processo Attuale (As-Is) e Criticità

## 2.1 Il processo attuale

Il processo si regge su strumenti non integrati: telefonate, e-mail, messaggi, file Excel e moduli cartacei.

### A. Gestione di una richiesta di servizio

1. L'OPT rileva il bisogno di un assistito e lo comunica al Banco per telefono, messaggio o e-mail.
2. Il Banco consulta elenchi e fogli di calcolo e individua un erogatore (operatore o OPT) vicino.
3. Il Banco contatta l'erogatore, che controlla la propria agenda e risponde.
4. Se la risposta è negativa, il Banco passa a un altro erogatore, finché ne trova uno disponibile. La ricerca è sequenziale.
5. Banco ed erogatore concordano l'appuntamento. Il Banco lo comunica all'OPT.
6. L'OPT avvisa l'assistito. L'erogatore eroga la prestazione.

Le richieste vengono trattate in ordine di arrivo, senza priorità per urgenza. Non è un servizio di emergenza.

### B. Rendicontazione trimestrale

1. Gli operatori pagati dal Banco compilano la scheda trimestrale e la inviano per e-mail, come file, PDF o cartaceo. Il Banco sollecita per telefono chi è in ritardo.
2. Il Banco raccoglie le schede, le consolida in un foglio di calcolo e **riscrive a mano i dati sul portale del Ministero**, campo per campo.
3. Come le OPT comunicano oggi al Banco i dati quantitativi di Sezione 1 non è noto. Il passaggio è segnato in giallo nel diagramma (OQ-14).

## 2.2 Analisi delle Criticità

### A. Passaggi manuali, attese e solleciti
* **Il Banco come intermediario:** ogni richiesta e ogni appuntamento passano dal Banco con più telefonate.
* **Ricerca a tentativi:** per trovare un erogatore il Banco chiama in sequenza finché trova una disponibilità, senza una vista condivisa di chi eroga cosa e quando.
* **Solleciti telefonici:** il Banco insegue gli operatori per le schede trimestrali e non ha prova che un avviso sia stato letto. La conferma di lettura è considerata "di vitale importanza" per le scadenze ministeriali.

### B. Informazioni frammentate
* **Misure erogate disperse:** circa 450 OPT, con informazioni su documenti diversi e non aggiornate. Manca la capacità di erogazione (quando l'OPT può erogare una misura).
* **Esito non strutturato:** l'OPT viene a sapere l'esito della richiesta a voce o per messaggio, senza una notifica tracciata.

### C. Doppio lavoro e rischio di errori
* **Doppia scrittura:** i dati passano da schede in formati diversi a un foglio di consolidamento e poi al portale. Il portale non accetta upload, quindi l'ultima trascrizione resta manuale. Ritardi, costi e rischio di errori di trascrizione nascono soprattutto nei passaggi intermedi.

---

# Attività 3: Processo Proposto (To-Be)

## 3.1 Il processo con PICUS

### A. Gestione di una richiesta di servizio

1. L'OPT richiedente inserisce la richiesta nel sistema e la invia al Banco, scegliendo una misura del catalogo. Il modulo non contiene dati identificativi dell'assistito.
2. La richiesta entra nella coda del Banco, in ordine cronologico, con stato *Inviata* visibile all'OPT.
3. Quando il Banco prende in carico la richiesta (la più vecchia in attesa), lo stato diventa *In lavorazione*. Il sistema suggerisce al Banco i candidati nell'ordine voluto dal committente: misura erogata, prossimità (stesso comune, poi comuni confinanti), operatori del programma prima delle OPT, minor numero di appuntamenti assegnati.
4. Il Banco sceglie l'erogatore, che può essere un'OPT erogatrice, un operatore pagato dal Banco o il Centro PICUS (può discostarsi dal suggerimento), e gli inoltra la richiesta come proposta. **Un candidato per volta.** Lo stato per l'OPT richiedente resta *In lavorazione*.
5. L’OPT erogatrice o l’operatore pagato dal Banco risponde dal proprio account. Il Banco registra la risposta per il Centro PICUS. Un rifiuto intermedio lascia la pratica *In lavorazione* e consente al Banco di aprire una nuova proposta (US-09).
6. Se nessuno è disponibile, la richiesta va al Centro PICUS in modalità remota. Se non esiste alcuna soluzione, il Banco rifiuta la richiesta e ne informa l'OPT, che può inviarne una nuova.
7. L’accettazione porta la pratica ad *Accettata*. L’OPT richiedente riceve una notifica interna e consulta nome operativo, tipo e comune dell’erogatore finale. Per la baseline, erogatore e OPT richiedente concordano l’appuntamento all’esterno di PICUS. La conferma e i dettagli dell’appuntamento restano da chiarire (OQ-17/C7).

Il sistema garantisce la presa in carico, non la soddisfazione della richiesta.

### B. Rendicontazione trimestrale

1. Il Banco invia ai destinatari giusti un promemoria di scadenza tramite il modulo comunicazioni.
2. Gli operatori pagati dal Banco compilano la scheda trimestrale nel sistema. Le OPT inseriscono i dati quantitativi di Sezione 1 e la capacità di erogazione.
3. Il Banco vede lo stato di consegna e sollecita via comunicazioni chi è in ritardo.
4. Il sistema produce un riepilogo consolidato, che il Banco usa per **inserire a mano** i dati nel portale del Ministero.

## 3.2 Stato ed esito della richiesta

L'OPT può vedere lo stato della propria richiesta, anche quello intermedio (esito del Refinement del 4 novembre, da validare con il committente). Gli stati sono una **nostra proposta**. Sono **quattro** per **decisione del PO dell'11/11, da validare con il gruppo e il committente** (sostituiscono i quattro del 4/11: *In coda*, *In attesa di risposta*, *Accettata*, *Rifiutata dal Banco*):

* *Inviata*: la richiesta è stata creata dall'OPT ed è in coda, in ordine di arrivo;
* *In lavorazione*: il Banco l'ha presa in carico (US-23, criterio 2) e la sta proponendo ai candidati, uno per volta. I rifiuti intermedi dei candidati non cambiano lo stato e l'OPT non li vede;
* *Accettata*: un candidato ha accettato e il Banco ha registrato l'accettazione;
* *Rifiutata*: il Banco chiude la richiesta con una motivazione sintetica. L'OPT, se serve ancora, ne invia una nuova.

```mermaid
stateDiagram-v2
  direction LR
  state "In lavorazione" as InLavorazione
  [*] --> Inviata: l'OPT invia la richiesta
  Inviata --> InLavorazione: il Banco la prende in carico
  InLavorazione --> Accettata: esito positivo della proposta corrente
  InLavorazione --> Rifiutata: il Banco chiude la richiesta con motivazione
  Accettata --> [*]
  Rifiutata --> [*]
```

Non esistono uno stato *Annullata* né *Completata* né un timeout automatico. L'OPT riceve una notifica in due casi:

* un candidato ha accettato e il Banco ha registrato l'accettazione;
* il Banco ha rifiutato la richiesta, con una motivazione sintetica. La richiesta si chiude (stato *Rifiutata*) e, se serve ancora, l'OPT ne invia una nuova.

Il Banco passa al candidato successivo solo dopo un rifiuto esplicito.

## 3.3 Matrice Comparativa As-Is e To-Be

| Fase | As-Is | To-Be | Beneficio |
| :--- | :--- | :--- | :--- |
| **Misure erogate** | Elenchi e file separati, non aggiornati | Dichiarazione dell'OPT nel sistema, con capacità di erogazione obbligatoria | Mappa aggiornabile da ogni OPT di cosa si eroga e quando |
| **Catalogo** | Gestito con note informali | Catalogo delle 11 misure configurabile dal Banco senza sviluppatori | Autonomia del Banco |
| **Invio richiesta (OPT richiedente → Banco)** | Telefono, e-mail, messaggi senza formato | Form con campi strutturati e nessun dato identificativo dell'assistito | Nessuna richiesta persa, privacy tutelata |
| **Coda delle richieste** | Nessuna vista condivisa | Coda cronologica delle richieste | Equità e tracciabilità. Nessuna priorità per urgenza |
| **Inoltro all'erogatore** | Chiamate in sequenza a tentativi | Il sistema suggerisce l'ordine dei candidati. Il Banco decide e inoltra la richiesta a un candidato per volta (OPT erogatrice, operatore o Centro PICUS) | Meno telefonate. La decisione resta all'uomo |
| **Risposta del candidato** | Telefonata e passaparola | Accetta o rifiuta nel sistema. Per il tipo 3 senza account il canale è da chiarire (OQ-01) | Esito tracciato |
| **Ripiego** | Ricerca continua | Centro PICUS in remoto, poi rifiuto motivato | Percorso definito fino alla fine |
| **Stato ed esito della richiesta** | Comunicato a voce o per messaggio | L'OPT vede lo stato della richiesta (*Inviata*, *In lavorazione*, *Accettata*, *Rifiutata*) e riceve una notifica quando è accettata o rifiutata | L'OPT sa a che punto è senza chiedere. Non c'è uno SLA rigido |
| **Appuntamento** | Triangolazione telefonica | Giorno, data e ora li concordano direttamente operatori/OPT erogatrici e OPT richiedente: PICUS fa da tramite e registra solo l'accettazione | Il conteggio delle assegnazioni alimenta il criterio di scelta |
| **Comunicazioni** | E-mail e chat non tracciate | Modulo con destinatari scelti (tutte le OPT, un gruppo di OPT, tutti gli operatori, un gruppo di operatori) e conferma di lettura | Prova di ricezione per le scadenze ministeriali |
| **Rendicontazione trimestrale** | Schede in formati diversi, solleciti telefonici, consolidamento a mano | Scheda digitale degli operatori pagati dal Banco, dati di Sezione 1 delle OPT, riepilogo esportabile | Meno passaggi intermedi e meno errori. L'inserimento nel portale resta manuale |

## 3.4 Ipotesi e punti da confermare

* Come le OPT comunicano oggi i dati di Sezione 1 (OQ-14).
* Canale di notifica: in-app, SMS o email (OQ-04).
* Contatto e risposta degli operatori di tipo 3 (OQ-01).
* Formato del riepilogo per il portale e accesso con SPID (OQ-15).
* Elenco e nomi degli stati visibili all'OPT: i quattro stati di 3.2 sono una decisione del PO dell'11/11, da validare con il gruppo e il committente, che suggerisce altri stati (C8, OQ-19).
* Giorno, data e ora dell'appuntamento: fuori dal sistema, gestiti da operatori e OPT (scelta del team del 4/11, OQ-17 riaperta: il PDF 01 §5.3 prevede conferma e dettagli dell'appuntamento, contraddizione C7).

