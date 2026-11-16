package picus.requests.domain;

/** Nota non valida (lunghezza o codice fiscale, QS-03): la pagina la mostra sotto il campo nota. */
public class InvalidNoteException extends IllegalArgumentException {
    public InvalidNoteException(String message) {
        super(message);
    }
}
