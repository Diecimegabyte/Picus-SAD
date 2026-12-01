# Video dei flussi d'uso di PICUS

Registrazioni dello schermo dell'app vera, fatte il 01/12/2026 sul branch `feature/149-grafica-usabilita` con i dati demo. Non sono generate: ogni fotogramma è la pagina disegnata da Chrome.
Il cerchio arancio indica il punto del clic o del tocco: il puntatore vero non compare nel flusso registrato.

- `desktop/`: 1440×900, MP4 H.264.
- `telefono/`: 390×844 a densità 2, cioè file 780×1688, MP4 H.264.

I video non hanno audio, titoli o tagli: sono il materiale grezzo da montare.
Per rifarli dopo una modifica all'interfaccia: [`tools/video-flussi`](../tools/video-flussi/README.md).

| File | Chi | Cosa mostra |
| --- | --- | --- |
| `01-benvenuto-e-accesso` | chiunque, poi OPT | Pagina di benvenuto con le animazioni di apertura, una domanda frequente, accesso |
| `02-opt-nuova-richiesta` | OPT | Nuova richiesta al Banco, ricerca tra le richieste, dettaglio nel pannello laterale |
| `03-banco-presa-in-carico-e-proposta` | Banco | Presa in carico della prima richiesta della coda, proposta all'erogatore suggerito con la mappa dei candidati |
| `04-erogatore-risponde-alla-proposta` | Operatore pagato dal Banco | Accettazione di una proposta ricevuta, storico |
| `05-opt-notifiche-degli-esiti` | OPT | Notifiche degli esiti, «Visualizza la richiesta», «Segna tutte come viste» |
| `06-banco-scrive-una-comunicazione` | Banco | Comunicazione a tutte le OPT con un'esclusione cercata per comune, testo formattato, invio, dettaglio con le letture |
| `07-opt-legge-e-conferma` | OPT | Apertura della comunicazione e conferma di lettura |
| `08-opt-dati-quantitativi` | OPT | Dati quantitativi del trimestre, salvataggio della bozza |
| `09-operatore-scheda-trimestrale` | Operatore pagato dal Banco | Scheda trimestrale, salvataggio della bozza |
| `10-banco-rendicontazione` | Banco | «Prepara il sollecito» dalla Scrivania (trimestre chiuso), dati quantitativi delle OPT, riepilogo per il portale |
| `11-banco-rete-e-catalogo` | Banco | Mappa dell'offerta, operatori, catalogo e nuova misura (non salvata) |
| `12-opt-misure-offerte` | OPT | Misure e capacità offerte alla rete |
| `13-storico-del-banco` | Banco | Storico delle proposte con il filtro per esito |
| `14-amministratore-nuovo-account` | Amministrazione account | Nuovo account OPT con dati di prova, pagina di importazione da CSV |

Password e dati che compaiono sono quelli demo e di prova (`picus-demo`, account «(prova)»), mai dati reali.
