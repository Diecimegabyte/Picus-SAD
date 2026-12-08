package picus.requests.domain;

/**
 * Pratiche già in carico a un erogatore (US-31): le mostra il Banco, non limitano la scelta.
 *
 * @param accepted proposte accettate con esito nel periodo richiesto
 * @param pending proposte ancora in attesa di risposta
 */
public record ProviderLoad(long accepted, long pending) {
    public static final ProviderLoad NONE = new ProviderLoad(0, 0);
}
