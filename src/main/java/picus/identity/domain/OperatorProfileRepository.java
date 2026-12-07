package picus.identity.domain;

import java.util.Optional;
import java.util.UUID;

/** Accesso ai profili degli operatori. L'implementazione JPA è nel livello {@code infrastructure}. */
public interface OperatorProfileRepository {

    /**
     * Cerca il profilo dell'account indicato.
     *
     * @param accountId identificativo dell'account
     * @return il profilo, o {@code Optional} vuoto se l'account non ne ha uno
     */
    Optional<OperatorProfile> findById(UUID accountId);

    /**
     * Salva un profilo.
     *
     * @param profile il profilo da salvare
     * @return il profilo salvato
     */
    OperatorProfile save(OperatorProfile profile);

    /**
     * Elimina fisicamente il profilo anagrafico dell'account indicato (art. 17 GDPR, #175).
     *
     * @param accountId identificativo dell'account
     */
    void deleteById(UUID accountId);
}