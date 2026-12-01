# Mockup della nuova interfaccia (#149)

Pagine HTML statiche per decidere grafica e usabilità prima di toccare il codice, come chiede la [#149](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/149). Non sono collegate all'app: nessun dato reale, nessuna chiamata al server. I dati sono quelli fittizi dei demo.

Coprono tutte le funzioni presenti in `main` al 01/12/2026 (commit `6a7cf6b`, più la PR #177 aperta per menu account e storico) per i quattro ruoli, più una pagina di benvenuto pubblica.

## Come aprirli

Serve un server locale, perché alcune pagine caricano la mappa con uno script. Dalla radice del repository:

```powershell
jwebserver -p 8090 -d "$PWD\mockups"
```

Poi apri <http://localhost:8090/>. `jwebserver` è incluso nel JDK 21 del progetto. Aprendo i file con un doppio clic quasi tutto funziona, ma la mappa potrebbe non comparire.

Se non vuoi avviare niente, guarda gli screenshot in [`screenshot/index.html`](screenshot/index.html) (desktop e telefono).

## Da dove partire

| Pagina | Cosa contiene |
| --- | --- |
| [`index.html`](index.html) | Indice di tutte le pagine, per area |
| [`benvenuto.html`](benvenuto.html) | Pagina pubblica che presenta il progetto prima dell'accesso |
| [`login.html`](login.html) | Accesso unico; i pulsanti «Solo per il mockup» aprono le quattro aree |
| [`revisione.html`](revisione.html) | **Revisione di fattibilità**: ogni funzione con colore (verde, giallo, arancione, rosso), cosa serve nel codice e quality scenario collegato |
| [`screenshot/index.html`](screenshot/index.html) | Tutte le schermate, desktop e telefono |

Le scelte grafiche sono descritte in [DESIGN.md](../DESIGN.md). La scelta sull'editor di testo delle comunicazioni è in [ADR-012](../docs/adr/ADR-012-testo-formattato-nelle-comunicazioni.md).

## Struttura

| Cartella | Contenuto |
| --- | --- |
| `assets/` | `mockup.css` (stile comune), `mockup.js` (menu per ruolo, elenchi, conferme, pannelli, paginazione), `mappa-dati.js` (mappa ISTAT generata), font e illustrazione |
| `opt/`, `banco/`, `operatore/`, `admin/` | Le pagine di ogni area |
| `tools/` | `screenshot.mjs` rigenera gli screenshot; `genera-dati-mappa.mjs` rigenera la mappa dai confini ISTAT |
| `screenshot/` | Immagini WebP generate, con indice |

## Rigenerare gli screenshot

Con il server sulla porta 8090 acceso e Google Chrome installato:

```powershell
node mockups/tools/screenshot.mjs
```

Lo script usa un Chrome senza finestra con un profilo temporaneo. Il percorso di Chrome si cambia con la variabile `CHROME`.

## Cosa non sono

- Non sono codice da copiare: nell'app lo stile va in `static/css/picus.css` e il JavaScript in `static/js/`, senza `style` e `script` nei template (DESIGN.md, Don'ts).
- Non decidono da soli: nomi nuovi, struttura e componenti vanno approvati dal gruppo prima di iniziare la #149.
- Le storie US-29…US-35 non ci sono, perché non sono ancora sviluppate. Fa eccezione il registro delle modifiche agli account, marcato come anteprima di US-35.
