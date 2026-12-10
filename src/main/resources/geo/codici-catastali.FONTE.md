# Fonte di `codici-catastali.csv`

Serve a mostrare il luogo di nascita ricavato dal codice fiscale dell'operatore (#174).

## Origine

- **Ente:** Istat, Sistema Informativo Territoriale delle Unità Amministrative e Statistiche (SITUAS), <https://situas.istat.it/>.
- **Report 61**, «Elenco dei codici e delle denominazioni delle unità territoriali», alla data **08/12/2026**. Sono 7.894 comuni attivi, aggiornati alle variazioni del 21/02/2026 (per esempio Castegnero Nanto, M439).
- **Report 128**, «Elenco comuni soppressi e non ricostituiti», periodo 17/03/1861 – 08/12/2026. Sono 2.637 eventi.
- **Scaricati** l'08/12/2026 dalle API pubbliche di SITUAS:
  - `POST /ShibO2Module/api/Report/Spool/2026-12-08/61`
  - `POST /ShibO2Module/api/Report/Spool/1861-03-17/128`
- **Licenza:** Creative Commons Attribuzione 4.0 (CC BY 4.0), come da [note legali Istat](https://www.istat.it/note-legali/). Attribuzione: «Fonte: Istat, SITUAS».

## Trasformazioni

1. Dai comuni attivi si tengono solo tre colonne:
   - codice catastale (`COD_CATASTO`);
   - denominazione in italiano (`COMUNE_IT`, oppure `COMUNE` se manca);
   - sigla automobilistica.
2. Dai comuni soppressi si tengono:
   - codice catastale;
   - denominazione;
   - sigla della provincia;
   - anno di soppressione.
3. Se un codice catastale è anche di un comune attivo, vince il comune attivo. Tra più soppressioni dello stesso codice vale la più recente.
4. Si scartano 18 righe senza un codice catastale nel formato lettera + tre cifre.
5. Il risultato ha 10.325 righe, ordinate per codice. Le colonne sono `codice_catastale;comune;sigla;soppresso_nel`, e `soppresso_nel` è vuoto per i comuni attivi. Il file è in UTF-8.

## Come si mostra

- **Comune attivo:** `Napoli (NA)`.
- **Comune soppresso:** `Nanto (VI), comune soppresso nel 2026`.
- **Stato estero:** i codici `Z…` non sono in questo elenco e si mostrano come `Stato estero (Z404)`.
- **Codice sconosciuto:** si mostra come `Codice catastale X999`.

## Aggiornamento

Ripetere i due download con la data del giorno e rigenerare il file con le regole sopra. Poi aggiornare data e conteggi in questa nota.
