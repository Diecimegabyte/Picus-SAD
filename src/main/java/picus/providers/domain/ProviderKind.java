package picus.providers.domain;

/** Tipologia interna del soggetto erogatore; il contratto pubblico usa ProviderType. */
public enum ProviderKind {
    OPT_EROGATRICE,
    OPERATORE_PAGATO_DAL_BANCO,
    CENTRO_PICUS,
    /** Operatore esterno messo a disposizione da un'OPT; risponde l'OPT di appartenenza. */
    OPERATORE_OPT
}
