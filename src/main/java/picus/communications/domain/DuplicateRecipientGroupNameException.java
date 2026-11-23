package picus.communications.domain;

/**
 * Eccezione di dominio sollevata quando esiste già un gruppo di destinatari con lo stesso nome
 * (confronto senza distinzione tra maiuscole e minuscole).
 */
public class DuplicateRecipientGroupNameException extends IllegalArgumentException {

    public DuplicateRecipientGroupNameException(String name) {
        super("Esiste già un gruppo di destinatari con il nome \"" + name + "\"");
    }
}
