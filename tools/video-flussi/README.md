# Video dei flussi d'uso

Registra i flussi principali di PICUS **dall'app vera**, in formato desktop (1440×900) e telefono (390×844, densità 2 → 780×1688).
I video non sono generati: Chrome mostra le pagine e il protocollo DevTools ne trasmette i fotogrammi (`Page.startScreencast`).
Un secondo Chrome li codifica con `MediaRecorder` in MP4/H.264 (WebM se l'MP4 non è disponibile). Servono solo Node 20+ e Chrome, nessun pacchetto da installare.

Il puntatore del mouse non compare nel flusso del protocollo. Per questo la registrazione mostra un cerchio arancio che si sposta sul punto cliccato. Sul telefono il cerchio indica il tocco.

## Uso

1. Avvia l'app sulla porta `8082` con il profilo `demo` per caricare gli utenti e i dati fittizi (H2 si azzera a ogni avvio): `mvn spring-boot:run "-Dspring-boot.run.profiles=demo" "-Dspring-boot.run.arguments=--server.port=8082"`. Lo script usa `http://localhost:8082`, oppure la variabile `BASE`.
2. Registra:
   ```
   node tools/video-flussi/flussi.mjs desktop video-flussi
   node tools/video-flussi/flussi.mjs telefono video-flussi
   ```
   Prima di ogni formato riavvia l'app: i flussi cambiano i dati (prese in carico, risposte, letture).
   Per un solo flusso passa il suo numero: `node tools/video-flussi/flussi.mjs desktop video-flussi 06`.
3. Controlla un video (durata, risoluzione e cinque fotogrammi in JPEG):
   ```
   node tools/video-flussi/controlla.mjs video-flussi/desktop/06-banco-scrive-una-comunicazione.mp4 controllo-06
   ```

4. Rivedi tutti i video di un formato in una sola immagine (quattro fotogrammi per video):
   ```
   node tools/video-flussi/provini.mjs video-flussi/telefono provini-telefono.png
   ```

I video vanno in `video-flussi/<formato>/`, con `esiti.json` (titolo, descrizione ed esito di ogni flusso; non serve nel repository).
Sul telefono le voci che non stanno nella barra in basso si aprono da «Altro», come farebbe una persona.
I video registrati il 01/12/2026 sono in `video-flussi/` alla radice del repository (aggiunti su richiesta, per chi li monta).
Se un flusso non riesce, lo script salva lo schermo del momento in `<nome>-ERRORE.jpg` e passa al successivo.

## Flussi

| N. | Chi | Cosa mostra |
| --- | --- | --- |
| 01 | chiunque, poi OPT | Pagina di benvenuto, una domanda frequente, accesso |
| 02 | OPT | Nuova richiesta al Banco, ricerca tra le richieste, dettaglio nel pannello laterale |
| 03 | Banco | Presa in carico della prima richiesta della coda, proposta all'erogatore suggerito con la mappa dei candidati |
| 04 | Operatore pagato dal Banco | Accettazione di una proposta ricevuta, storico |
| 05 | OPT | Notifiche degli esiti, «Visualizza la richiesta», «Segna tutte come viste» |
| 06 | Banco | Comunicazione a tutte le OPT con un'esclusione cercata per comune, testo formattato, invio, dettaglio con le letture |
| 07 | OPT | Apertura della comunicazione e conferma di lettura |
| 08 | OPT | Dati quantitativi del trimestre, salvataggio della bozza |
| 09 | Operatore pagato dal Banco | Scheda trimestrale, salvataggio della bozza |
| 10 | Banco | «Prepara il sollecito» dalla Scrivania (trimestre chiuso), dati quantitativi delle OPT, riepilogo per il portale |
| 11 | Banco | Mappa dell'offerta, operatori, catalogo e nuova misura (non salvata) |
| 12 | OPT | Misure e capacità offerte alla rete |
| 13 | Banco | Storico delle proposte con il filtro per esito |
| 14 | Amministrazione account | Nuovo account OPT (dati di prova), pagina di importazione da CSV |

Le password e i codici che compaiono sono quelli dei dati demo e di prova (`picus-demo`, account «(prova)»), mai dati reali.