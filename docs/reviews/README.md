# Reviews e retrospettive

Sprint Review, Retrospective, Planning e burndown di ogni Sprint.

| Sprint | Planning | Review | Retrospettiva | Burndown |
| --- | --- | --- | --- | --- |
| S1 | - | 5 novembre 2026 | [20 novembre 2026 (#32)](S1-retrospettiva.md) (completata con 3 azioni concordate A1-A3) | [S1-burndown.md](S1-burndown.md) |
| S2 (6–19 novembre) | [13 novembre 2026](S2-planning.md) | [20 novembre 2026 (#46)](S2-registro-review.md) (conclusa con successo; [preparazione](S2-preparazione-review-mvp.md)) | Da pianificare per S3, distinta dalla retrospettiva S1 | [burndown-S2](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/burndown/burndown-S2.md) (automatico, finale al 19/11: 28 issue, 90 punti, 0 rimasti) |
| S3 (20 novembre – 3 dicembre) | [proposte S3](S3-proposte-user-story.md) (nessun verbale di planning formale) | [3 dicembre 2026 (preparazione)](S3-preparazione-review.md) · [consuntivo (#178)](S3-consuntivo.md) · [piano finale (#182)](S3-piano-finale.md) | Da svolgere al termine di S3 | [burndown-S3](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/burndown/burndown-S3.md) (automatico al 02/12: 38 issue, 63 punti, 20 rimasti, 29 senza stima) |

Il [consuntivo S3](S3-consuntivo.md) riporta il riscontro dei numeri sullo [snapshot automatico del 02/12 (`8aeb37d`)](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/8aeb37d/burndown-S3.md), la riconciliazione dei test (**912** sulla baseline `823af4d`; **913** dopo `#208` in `fa9ffe6`; **917** su `main` dopo `#212` in `1052281` e `#201` in `dfbe767`) e le **quattro azioni ancora aperte** sul Project #13. La verifica documentale non certifica l'allineamento live della board.

[Riscontro della Sprint Review S1 (#33)](S1-feedback-review.md) con decisioni documentate, allineamenti e verifiche ancora aperte.

## Daily Scrum e impedimenti

**Daily Scrum.** In formato scritto e asincrono, sul gruppo WhatsApp del team: ognuno scrive cosa ha fatto, cosa farà e se è bloccato. Quando serve allinearsi a voce ci si riunisce su Discord. Le decisioni che riguardano issue o documenti vanno riportate nella issue corrispondente, perché il gruppo WhatsApp non è tracciato nel repository.

**Impedimenti.** Una issue bloccata riceve la label `blocked`, con il motivo in un commento sulla issue, e si segnala sul gruppo WhatsApp allo Scrum Master. Quando l'impedimento è risolto si toglie la label.

**Story point.** Campo `Estimate` della board, con la scala 1, 2, 3, 5, 8, 13 già usata nel Refinement. Il burndown automatico descritto sotto legge questo campo.
## Burndown automatico

Dallo Sprint S2 il burndown viene calcolato ogni giorno da una GitHub Action (`.github/workflows/burndown.yml`) a partire dalla board del progetto (GR-04-Project, Project n. 13). Non va aggiornato a mano.

**Cosa fa.** Prende le issue dell'iteration corrente (sono escluse pull request ed Epic, cioè le issue con label `type: epic`) e calcola per ogni giorno dello Sprint il lavoro rimasto, in **story point**: si usa il campo `Estimate` della board e le issue senza stima contano **1 punto**. Il grafico dichiara quante issue sono senza stima. Una issue conta come completata nel giorno (fuso Europe/Rome) della sua chiusura su GitHub, non quando la card passa a Done.

**Dove si trova.** Gli output non sono su `main` (la Definition of Done vieta gli artefatti generati) ma sul branch [`burndown`](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/tree/burndown), con tre file per Sprint, dove N è il numero dell'iteration:

* `burndown-SN.png`, il grafico: ad esempio [burndown-S2.png](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/burndown/burndown-S2.png?raw=true);
* `burndown-SN.md`, la pagina con grafico, tabella giorno per giorno ed elenco delle issue con punti, stato e data di chiusura;
* `burndown-SN.csv`, gli stessi dati giornalieri.

**Quando gira.** Ogni giorno alle 05:00 UTC (le 06:00 in inverno, le 07:00 in estate). Per lanciarlo subito: scheda *Actions* della repository, workflow *Burndown*, *Run workflow*; il campo opzionale `iteration` accetta un titolo come `Iteration 2` (vuoto = iteration corrente).

**Come lanciarlo in locale.** Servono Python 3.12 o successivo e la GitHub CLI autenticata con gli scope `repo` e `project` (`gh auth refresh -s project`). Dalla radice della repository:

```
python -m venv .venv
.venv/Scripts/pip install -r tools/burndown/requirements.txt    # Linux/macOS: .venv/bin/pip
.venv/Scripts/python tools/burndown/burndown.py --out burndown-out
```

Opzioni: `--iteration "Iteration 2"`, `--today AAAA-MM-GG`, `--org`, `--project`. La cartella `.venv/` è ignorata da git; la cartella di output va scelta fuori dalla repository, o cancellata dopo l'uso. I test si lanciano con `python -m unittest` dalla cartella `tools/burndown`.

**Come creare il secret `PROJECT_READ_TOKEN`.** Il token predefinito delle Action non può leggere i Project dell'organizzazione, serve un token personale (da fare una sola volta, da un membro che vede la board):

1. Su GitHub: *Settings* del proprio profilo, *Developer settings*, *Personal access tokens*, *Tokens (classic)*, *Generate new token (classic)*.
2. Nome `picus-burndown`, scadenza a fine corso, scope `read:project` e `repo`. Se l'organizzazione usa SSO, autorizzare il token per l'organizzazione (*Configure SSO*).
3. Copiare il token (si vede una sola volta).
4. Nella repository: *Settings*, *Secrets and variables*, *Actions*, *New repository secret*; nome `PROJECT_READ_TOKEN`, valore il token. Serve il ruolo di amministratore della repository.
5. Lanciare il workflow a mano (*Run workflow*) per verificare.

Finché il secret manca il workflow termina con successo e mostra un avviso, senza generare nulla. Il token viene usato solo per leggere la board; la pubblicazione sul branch `burndown` usa il `GITHUB_TOKEN` della Action. Alla scadenza del token il workflow va in errore: basta crearne uno nuovo e aggiornare il secret.

**Limiti noti.**

* Lo scope è quello **attuale** della board: le issue aggiunte o tolte dall'iteration a Sprint iniziato non sono ricostruite storicamente.
* Vale solo ciò che è sulla board: serve che le issue dello Sprint abbiano il campo `Iteration` e, per avere punti veri, `Estimate`. Con tutte le issue senza stima il grafico conta le issue.
* Una issue riaperta torna a contare come lavoro rimasto; il grafico riflette lo stato di oggi della sua chiusura, non la storia degli eventi.
* Il branch `burndown` contiene solo gli output (nessun codice) e viene aggiornato con un commit al giorno, solo se i file cambiano.

Evidenze tecniche della [prova MVP del 15/11/2026](S2-evidenze-demo-2026-11-15.md): avvio pulito, FIFO, proposte/esiti e isolamento, con immagini e limiti. Non sono un verbale della review del gruppo.
