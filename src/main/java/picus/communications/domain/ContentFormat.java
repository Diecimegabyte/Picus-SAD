package picus.communications.domain;

/**
 * Formato del testo di una comunicazione (ADR-012).
 *
 * <p>{@link #PLAIN} è il testo semplice di sempre, mostrato con escape e diviso in paragrafi sulle righe vuote.
 * {@link #HTML} è il testo formattato dell'editor, già pulito dal server con la lista chiusa di tag prima del salvataggio:
 * solo per questo si può mostrare senza escape.
 */
public enum ContentFormat {
    /** Testo semplice. */
    PLAIN,
    /** Testo formattato e già pulito. */
    HTML
}
