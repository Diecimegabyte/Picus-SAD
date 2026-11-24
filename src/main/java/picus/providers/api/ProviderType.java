package picus.providers.api;

/**
 * Tipi di erogatore (Fonte: requisiti).
 */
public enum ProviderType {

    /** OPT che eroga la misura. */
    OPT_EROGATRICE,

    /** Operatore pagato dal Banco. */
    OPERATORE_PAGATO_DAL_BANCO,

    /** Centro PICUS. */
    CENTRO_PICUS,

    /** Operatore esterno messo a disposizione da un'OPT (tipo 3): risponde l'OPT di appartenenza. */
    OPERATORE_OPT
}
