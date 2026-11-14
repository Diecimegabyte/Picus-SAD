# Matrice ruolo-funzione (US-03, AB-01)

Proposta del 14/11/2026, da validare con il gruppo. Ogni riga è verificata per tutti e quattro i ruoli da `RoleAccessMatrixTests`, usando MockMvc e la configurazione di sicurezza reale.

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Area OPT (`/opt`, `/opt/**`) | Sì | No | No | No |
| Area Banco (`/banco`, `/banco/**`) | No | Sì | No | No |
| Area operatore (`/operatore`) | No | No | Sì, senza dati di richieste | No |
| Area account (`/admin`, `/admin/**`) | No | No | No | Sì |
| Liste delle richieste dell'operatore (`/operatore/**`) | No | No | No | No |
| Home, cambio password e logout | Sì | Sì | Sì | Sì |
| Login e recupero credenziali | Pubblici | Pubblici | Pubblici | Pubblici |

Le aree iniziali non implementano la gestione degli account (US-01), il reporting o le proposte agli operatori. Le rotte non implementate non diventano funzionalità disponibili per il solo fatto di avere una regola di accesso.

La protezione per ruolo non basta all'isolamento tra OPT: le letture dei dati delle richieste devono usare l'organizzazione dell'utente autenticato e repository con `organizationId` obbligatorio (K6, ADR-005). La prova HTTP con due OPT entra nella PR separata delle richieste. AB-01 resta aperta fino a quella verifica e alla validazione della matrice da parte del gruppo.

Gli account demo, BCrypt, CSRF, gli header di sicurezza e il cambio/reset password approvati in US-02 sono riusati da main. Nessun blocco dopo tentativi, scadenza periodica delle password, rate limit o durata di conservazione dell'audit viene introdotto.
