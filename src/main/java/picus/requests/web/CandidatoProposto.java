package picus.requests.web;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import picus.providers.api.ProviderType;
import picus.providers.api.ProviderView;

/**
 * Riga di un candidato nel dettaglio Banco: dice perché è in quella posizione (US-08b) con vicinanza e carico,
 * più una frase per il Centro PICUS. L'ordine arriva già deciso da {@code RequestService}: qui si
 * traduce soltanto in parole, così il template mostra e non decide.
 *
 * @param provider candidato
 * @param vicinanza vicinanza al comune della richiesta, o {@code null} se quel comune non è noto
 * @param carico appuntamenti accettati, in parole
 * @param suggerito se è il primo della lista non filtrata
 * @param motivo per il Centro PICUS, perché è primo o in fondo; per gli altri {@code null}
 */
public record CandidatoProposto(ProviderView provider, Vicinanza vicinanza, String carico, boolean suggerito,
        String motivo) {

    /** Stesse parole e stessi colori della legenda della mappa. */
    public enum Vicinanza {
        STESSO_COMUNE("Nel comune della richiesta", "v-stesso"),
        CONFINANTE("Comune confinante", "v-confinante"),
        LONTANO("Più lontano", "v-lontano"),
        REMOTO("Da remoto", "v-remoto");

        private final String label;
        private final String classe;

        Vicinanza(String label, String classe) {
            this.label = label;
            this.classe = classe;
        }

        public String getLabel() {
            return label;
        }

        public String getClasse() {
            return classe;
        }
    }

    /**
     * Righe nell'ordine ricevuto.
     *
     * @param candidati candidati già ordinati (ed eventualmente filtrati)
     * @param suggeritoId primo candidato della lista non filtrata
     * @param appuntamenti proposte accettate per candidato; chi manca ne ha zero
     * @param comuneRichiestaNoto se il comune dell'OPT richiedente è noto: senza, la vicinanza non ha riferimento
     */
    static List<CandidatoProposto> elenco(List<ProviderView> candidati, UUID suggeritoId,
            Map<UUID, Long> appuntamenti, boolean comuneRichiestaNoto) {
        return candidati.stream().map(p -> {
            boolean suggerito = p.id().equals(suggeritoId);
            Vicinanza vicinanza = comuneRichiestaNoto ? vicinanza(p) : null;
            String carico = carico(appuntamenti.getOrDefault(p.id(), 0L));
            return new CandidatoProposto(p, vicinanza, carico, suggerito, motivo(p, suggerito, comuneRichiestaNoto));
        }).toList();
    }

    /** Il Centro PICUS lavora da remoto: la sua sede non conta per la vicinanza e non ha carico da mostrare. */
    public boolean remoto() {
        return provider.type() == ProviderType.CENTRO_PICUS;
    }

    /** Comune in cui il candidato lavora rispetto alla richiesta: per un operatore può essere un comune coperto. */
    public String comune() {
        return provider.nearestMunicipality();
    }

    /** Sede, solo quando è diversa dal comune mostrato: altrimenti {@code null}. */
    public String sede() {
        return provider.municipality().equalsIgnoreCase(provider.nearestMunicipality()) ? null : provider.municipality();
    }

    /** Etichetta del tipo, la stessa del filtro della pagina. */
    public String tipo() {
        return tipo(provider.type());
    }

    private static Vicinanza vicinanza(ProviderView p) {
        if (p.type() == ProviderType.CENTRO_PICUS) { return Vicinanza.REMOTO; }
        return switch (p.proximityRank()) {
            case 0 -> Vicinanza.STESSO_COMUNE;
            case 1 -> Vicinanza.CONFINANTE;
            default -> Vicinanza.LONTANO;
        };
    }

    private static String motivo(ProviderView p, boolean suggerito, boolean comuneRichiestaNoto) {
        // Regola 3 di US-08b: il Centro è primo solo se nessun altro è in zona, altrimenti è in fondo.
        if (p.type() == ProviderType.CENTRO_PICUS) {
            if (suggerito && !comuneRichiestaNoto) {
                return "Manca il comune della richiesta per valutare la vicinanza: il Centro PICUS lavora da remoto.";
            }
            return suggerito
                ? "Nessun erogatore nello stesso comune o in un comune confinante: il Centro PICUS lavora da remoto."
                : "In fondo: ci sono erogatori nella zona della richiesta.";
        }
        // Per gli altri pillola, tipo e carico dicono già tutto: una frase li ripeterebbe.
        return null;
    }

    private static String carico(long n) {
        return n == 0 ? "Nessun appuntamento accettato"
            : n == 1 ? "1 appuntamento accettato" : n + " appuntamenti accettati";
    }

    private static String tipo(ProviderType type) {
        return switch (type) {
            case OPT_EROGATRICE -> "OPT erogatrice";
            case OPERATORE_PAGATO_DAL_BANCO -> "Operatore pagato dal Banco";
            case CENTRO_PICUS -> "Centro PICUS";
            case OPERATORE_OPT -> "Operatore di un'OPT";
        };
    }
}
