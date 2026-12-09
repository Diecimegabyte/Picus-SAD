package picus.communications.application;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import picus.communications.api.RecipientGroupSummaryView;
import picus.communications.api.ResolvedRecipientView;
import picus.communications.domain.AudienceType;
import picus.communications.domain.RecipientGroupNotFoundException;
import picus.communications.domain.RecipientGroupType;
import picus.identity.api.IdentityQueryService;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;

/**
 * Unico punto che trasforma la scelta del Banco in destinatari (ADR-010 §2, US-24 AC 3).
 *
 * <p>Le esclusioni puntuali valgono per tutti i tipi e si applicano qui, prima di salvare. Un nuovo
 * tipo di destinatario si aggiunge in questa classe e da nessun'altra parte.
 *
 * <p>Finché il passo 2 di ADR-010 non introduce lo snapshot {@code communication_recipients}, il
 * risultato si traduce nel modello di US-12a: senza esclusioni «tutte le OPT» e «tutti gli operatori»
 * restano {@code ALL_*}; con esclusioni o con un gruppo diventano {@code SPECIFIC_*} con gli
 * identificativi risolti adesso, quindi una modifica successiva del gruppo non cambia chi doveva riceverla.
 */
@Component
@RequiredArgsConstructor
class RecipientResolver {

    private final OrganizationQueryService organizationQueries;
    private final IdentityQueryService identityQueries;
    private final RecipientGroupService recipientGroups;

    /**
     * Destinatari che il Banco può vedere ed escludere per una scelta, senza esclusioni.
     *
     * @param audience tipo di destinatario scelto
     * @param groupId gruppo scelto, solo per {@link AudienceType#GRUPPO}
     * @return destinatari ordinati per nome
     */
    List<ResolvedRecipientView> candidates(AudienceType audience, UUID groupId) {
        return switch (Objects.requireNonNull(audience, "Scegli a chi mandare la comunicazione")) {
            case TUTTE_LE_OPT, OPT_SCELTE -> organizationQueries.findAllOpts().stream()
                .sorted(Comparator.comparing(OrganizationView::name, String.CASE_INSENSITIVE_ORDER))
                .map(opt -> new ResolvedRecipientView(opt.id(), opt.name(),
                    picus.communications.api.RecipientGroupType.OPT, opt.municipality()))
                .toList();
            case TUTTI_GLI_OPERATORI, OPERATORI_SCELTI -> identityQueries.findActiveOperators().stream()
                .sorted(Comparator.comparing(op -> op.displayName(), String.CASE_INSENSITIVE_ORDER))
                .map(op -> new ResolvedRecipientView(op.id(), op.displayName(),
                    picus.communications.api.RecipientGroupType.OPERATORE, op.operatorType()))
                .toList();
            case GRUPPO -> recipientGroups.resolveRecipients(requireGroup(groupId), Set.of());
        };
    }

    /**
     * Risolve la scelta del Banco e toglie gli esclusi.
     *
     * @param audience tipo di destinatario scelto
     * @param groupId gruppo scelto, solo per {@link AudienceType#GRUPPO}
     * @param excludedIds destinatari da togliere da questo invio; quelli estranei sono ignorati
     * @param selectedIds destinatari spuntati, solo per {@link AudienceType#OPERATORI_SCELTI} e {@link AudienceType#OPT_SCELTE};
     *                    quelli non più presenti nell'elenco sono ignorati
     * @return destinatari effettivi e come salvarli
     * @throws IllegalArgumentException se manca il gruppo, se non è spuntato nessun destinatario o se non ne resta nessuno
     * @throws RecipientGroupNotFoundException se il gruppo non esiste
     */
    ResolvedAudience resolve(AudienceType audience, UUID groupId, Set<UUID> excludedIds, Set<UUID> selectedIds) {
        List<ResolvedRecipientView> all = candidates(audience, groupId);
        if (audience == AudienceType.OPERATORI_SCELTI || audience == AudienceType.OPT_SCELTE) {
            all = selected(all, selectedIds, audience == AudienceType.OPT_SCELTE);
        }
        Set<UUID> excluded = excludedIds != null ? excludedIds : Set.of();
        List<ResolvedRecipientView> kept = all.stream().filter(r -> !excluded.contains(r.recipientId())).toList();
        int removed = all.size() - kept.size();
        if (kept.isEmpty()) {
            throw new IllegalArgumentException(all.isEmpty()
                ? "Il gruppo scelto oggi non ha destinatari: scegli un altro gruppo."
                : "Hai escluso tutti i destinatari: togline almeno uno dagli esclusi.");
        }

        boolean operators = audience == AudienceType.TUTTI_GLI_OPERATORI || audience == AudienceType.OPERATORI_SCELTI
            || (audience == AudienceType.GRUPPO && groupSummary(groupId).targetType() == picus.communications.api.RecipientGroupType.OPERATORE);
        String label = switch (audience) {
            case OPERATORI_SCELTI -> kept.size() + (kept.size() == 1 ? " operatore scelto" : " operatori scelti");
            case OPT_SCELTE -> kept.size() + (kept.size() == 1 ? " OPT scelta" : " OPT scelte");
            default -> label(audience, groupId) + (removed == 0 ? "" : ", tranne " + removed);
        };
        Set<UUID> ids = kept.stream().map(ResolvedRecipientView::recipientId).collect(Collectors.toCollection(LinkedHashSet::new));

        if (audience == AudienceType.TUTTE_LE_OPT && removed == 0) {
            return new ResolvedAudience(RecipientGroupType.ALL_OPTS, Set.of(), Set.of(), label, kept.size(), kept);
        }
        if (audience == AudienceType.TUTTI_GLI_OPERATORI && removed == 0) {
            return new ResolvedAudience(RecipientGroupType.ALL_OPERATORS, Set.of(), Set.of(), label, kept.size(), kept);
        }
        return operators
            ? new ResolvedAudience(RecipientGroupType.SPECIFIC_OPERATORS, Set.of(), ids, label, kept.size(), kept)
            : new ResolvedAudience(RecipientGroupType.SPECIFIC_OPTS, ids, Set.of(), label, kept.size(), kept);
    }

    private String label(AudienceType audience, UUID groupId) {
        return switch (audience) {
            case TUTTE_LE_OPT -> "Tutte le OPT";
            case TUTTI_GLI_OPERATORI -> "Tutti gli operatori";
            case GRUPPO -> "Gruppo «" + groupSummary(groupId).name() + "»";
            case OPERATORI_SCELTI -> "Operatori scelti";
            case OPT_SCELTE -> "OPT scelte";
        };
    }

    /** Solo i destinatari spuntati, nell'ordine dell'elenco; senza spunte la scelta non ha senso. */
    private static List<ResolvedRecipientView> selected(List<ResolvedRecipientView> choices, Set<UUID> selectedIds, boolean opts) {
        if (selectedIds == null || selectedIds.isEmpty()) {
            throw new IllegalArgumentException(opts
                ? "Spunta almeno un'OPT a cui mandare la comunicazione."
                : "Spunta almeno un operatore a cui mandare la comunicazione.");
        }
        List<ResolvedRecipientView> kept = choices.stream().filter(r -> selectedIds.contains(r.recipientId())).toList();
        if (kept.isEmpty()) {
            throw new IllegalArgumentException(opts
                ? "Le OPT spuntate non sono più nell'elenco: scegline altre."
                : "Gli operatori spuntati non sono più attivi: scegline altri.");
        }
        return kept;
    }

    private RecipientGroupSummaryView groupSummary(UUID groupId) {
        return recipientGroups.findGroupSummaryById(requireGroup(groupId))
            .orElseThrow(() -> new RecipientGroupNotFoundException(groupId));
    }

    private static UUID requireGroup(UUID groupId) {
        if (groupId == null) {
            throw new IllegalArgumentException("Scegli il gruppo a cui mandare la comunicazione.");
        }
        return groupId;
    }

    /**
     * Destinatari effettivi di un invio, nella forma del modello attuale.
     *
     * @param storedType come si salva chi riceve
     * @param organizationIds OPT selezionate, vuoto per gli altri tipi
     * @param operatorIds account operatore selezionati, vuoto per gli altri tipi
     * @param label a chi è andata, come la legge il Banco
     * @param count quanti destinatari ricevono la comunicazione
     * @param recipients destinatari effettivi, esclusi tolti: diventano le righe dello snapshot (ADR-010 §1)
     */
    record ResolvedAudience(RecipientGroupType storedType, Set<UUID> organizationIds, Set<UUID> operatorIds,
            String label, int count, List<ResolvedRecipientView> recipients) {

        ResolvedAudience {
            recipients = recipients == null ? List.of() : List.copyOf(recipients);
        }

        /** Senza l'elenco dei destinatari: per i test che non guardano lo snapshot. */
        ResolvedAudience(RecipientGroupType storedType, Set<UUID> organizationIds, Set<UUID> operatorIds,
                String label, int count) {
            this(storedType, organizationIds, operatorIds, label, count, List.of());
        }
    }
}
