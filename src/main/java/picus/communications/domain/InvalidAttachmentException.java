package picus.communications.domain;

/**
 * Eccezione di dominio lanciata quando un allegato viola i vincoli di formato, dimensione o integrità (US-13).
 */
public class InvalidAttachmentException extends IllegalArgumentException {

    public InvalidAttachmentException(String message) {
        super(message);
    }
}