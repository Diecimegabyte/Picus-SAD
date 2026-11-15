package picus.requests.domain;

/** Operazione non ammessa nello stato corrente della pratica: l'utente deve aggiornare la pagina (409). */
public class InvalidTransitionException extends IllegalStateException {
    public InvalidTransitionException(String message) { super(message); }
}
