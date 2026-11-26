package picus.providers.domain;

/** Categoria della scheda operatore (US-06): chi risponde alla proposta e da dove arrivano i contatti. */
public enum OperatorSheetCategory {
    /** Operatore pagato dal Banco, collegato al suo account: i contatti vengono dall'identità. */
    OPERATORE_DEL_BANCO,
    /** Operatore di tipo 3 messo a disposizione da un'OPT: risponde l'OPT di appartenenza. */
    OPERATORE_OPT,
    /** Psicologo interno del Centro PICUS: risponde il Banco. */
    CENTRO_PICUS
}
