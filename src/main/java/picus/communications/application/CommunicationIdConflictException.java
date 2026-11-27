package picus.communications.application;

import java.util.UUID;

/**
 * L'identificativo dell'invio appartiene già a una comunicazione salvata con dati diversi:
 * non è la ripetizione dello stesso invio ma una nuova composizione, che va inviata con un nuovo identificativo.
 */
public class CommunicationIdConflictException extends RuntimeException {

    public CommunicationIdConflictException(UUID communicationId) {
        super("L'invio " + communicationId + " risulta già salvato con dati diversi");
    }
}
