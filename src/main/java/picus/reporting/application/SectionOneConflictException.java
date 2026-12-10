package picus.reporting.application;

/**
 * Un altro salvataggio della stessa consegna di Sezione 1 è arrivato prima e questo non è stato salvato (US-21).
 * Il messaggio dice all'OPT che cosa è successo e si può mostrare così com'è.
 */
public class SectionOneConflictException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    SectionOneConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
