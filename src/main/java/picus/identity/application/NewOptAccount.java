package picus.identity.application;

/**
 * Dati per creare l'account di una OPT insieme alla sua anagrafica (US-01, criterio 1).
 *
 * @param username username di accesso
 * @param email email di accesso
 * @param initialPassword password iniziale scelta dall'Amministratore e comunicata fuori dall'app
 * @param name ragione sociale
 * @param municipalityCode codice ISTAT del comune
 * @param address indirizzo
 * @param taxCode codice fiscale
 * @param contactPerson referente
 */
public record NewOptAccount(
        String username,
        String email,
        String initialPassword,
        String name,
        String municipalityCode,
        String address,
        String taxCode,
        String contactPerson) {
}
