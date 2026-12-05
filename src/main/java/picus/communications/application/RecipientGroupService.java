package picus.communications.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.api.GroupCompositionType;
import picus.communications.api.RecipientGroupType;
import picus.communications.api.RecipientGroupSummaryView;
import picus.communications.api.ResolvedRecipientView;
import picus.communications.domain.CompositionMethod;
import picus.communications.domain.DuplicateRecipientGroupNameException;
import picus.communications.domain.RecipientGroup;
import picus.communications.domain.RecipientGroupNotFoundException;
import picus.communications.domain.RecipientGroupRepository;
import picus.communications.domain.RecipientGroupTarget;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.OperatorAccountView;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationView;

/**
 * Servizio applicativo per la gestione dei gruppi di destinatari e la risoluzione dei recapiti (US-24, ADR-007).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecipientGroupService {

    private static final List<String> DEFAULT_OPT_TYPOLOGIES = List.of(
            "Parrocchia", "Comune", "Protezione Civile", "Altro");

    private static final List<String> DEFAULT_OPERATOR_TYPOLOGIES = List.of(
            "Interno", "Esterno sul territorio");

    private final RecipientGroupRepository recipientGroups;
    private final OrganizationQueryService organizationQueries;
    private final IdentityQueryService identityQueries;

    /**
     * Elenca tutti i gruppi di destinatari definiti dal Banco.
     */
    @Transactional(readOnly = true)
    public List<RecipientGroupSummaryView> listAllGroups() {
        return recipientGroups.findAll().stream()
                .map(this::toSummaryView)
                .sorted(Comparator.comparing(RecipientGroupSummaryView::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /**
     * Elenca i gruppi per tipologia di destinatari.
     */
    @Transactional(readOnly = true)
    public List<RecipientGroupSummaryView> listGroupsByTargetType(RecipientGroupType targetType) {
        if (targetType == null) {
            return listAllGroups();
        }
        return recipientGroups.findByTargetType(toDomainTarget(targetType)).stream()
                .map(this::toSummaryView)
                .sorted(Comparator.comparing(RecipientGroupSummaryView::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /**
     * Cerca un gruppo per identificativo e restituisce la vista sintetica.
     */
    @Transactional(readOnly = true)
    public Optional<RecipientGroupSummaryView> findGroupSummaryById(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return recipientGroups.findById(id).map(this::toSummaryView);
    }

    /**
     * Restituisce i dettagli completi del gruppo e i destinatari risolti.
     */
    @Transactional(readOnly = true)
    public RecipientGroupDetailsView getGroupDetails(UUID id) {
        return getGroupDetails(id, Set.of());
    }

    /**
     * Restituisce i dettagli completi del gruppo applicando esclusioni simulate.
     */
    @Transactional(readOnly = true)
    public RecipientGroupDetailsView getGroupDetails(UUID id, Set<UUID> simulatedExclusions) {
        RecipientGroup group = recipientGroups.findById(id)
                .orElseThrow(() -> new RecipientGroupNotFoundException(id));
        List<ResolvedRecipientView> resolved = resolveRecipients(group, simulatedExclusions);

        return new RecipientGroupDetailsView(
                group.getId(),
                group.getVersion(),
                group.getName(),
                group.getDescription(),
                toApiTarget(group.getTargetType()),
                toApiComposition(group.getCompositionType()),
                group.getFilterTypology(),
                group.getMemberIds(),
                resolved,
                group.getCreatedAt(),
                group.getCreatedBy(),
                group.getUpdatedAt(),
                group.getUpdatedBy()
        );
    }

    /**
     * Crea un nuovo gruppo di destinatari (AC 1).
     */
    @Transactional
    public UUID createGroup(CreateRecipientGroupCommand command, String operatorUsername) {
        Objects.requireNonNull(command, "Il comando di creazione è obbligatorio");
        String name = command.name() != null ? command.name().trim() : "";
        if (name.isBlank()) {
            throw new IllegalArgumentException("Il nome del gruppo è obbligatorio");
        }
        if (recipientGroups.existsByNameIgnoreCase(name)) {
            throw new DuplicateRecipientGroupNameException(name);
        }

        RecipientGroupTarget targetType = toDomainTarget(command.targetType());
        CompositionMethod compositionType = toDomainComposition(command.compositionType());

        RecipientGroup group = new RecipientGroup(
                name,
                command.description(),
                targetType,
                compositionType,
                command.filterTypology(),
                validMembers(command.targetType(), command.compositionType(), command.memberIds()),
                operatorUsername,
                Instant.now()
        );

        RecipientGroup saved = recipientGroups.save(group);
        log.info("Gruppo destinatari {} ({}) creato", saved.getId(), saved.getName());
        return saved.getId();
    }

    /**
     * Modifica un gruppo di destinatari esistente (AC 1).
     */
    @Transactional
    public void updateGroup(UUID id, UpdateRecipientGroupCommand command, String operatorUsername) {
        Objects.requireNonNull(id, "Identificativo gruppo obbligatorio");
        Objects.requireNonNull(command, "Il comando di aggiornamento è obbligatorio");
        RecipientGroup group = recipientGroups.findById(id)
                .orElseThrow(() -> new RecipientGroupNotFoundException(id));

        String name = command.name() != null ? command.name().trim() : "";
        if (name.isBlank()) {
            throw new IllegalArgumentException("Il nome del gruppo è obbligatorio");
        }
        if (recipientGroups.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateRecipientGroupNameException(name);
        }

        RecipientGroupTarget targetType = toDomainTarget(command.targetType());
        CompositionMethod compositionType = toDomainComposition(command.compositionType());

        group.update(
                name,
                command.description(),
                targetType,
                compositionType,
                command.filterTypology(),
                validMembers(command.targetType(), command.compositionType(), command.memberIds()),
                operatorUsername,
                Instant.now()
        );

        recipientGroups.save(group);
        log.info("Gruppo destinatari {} ({}) aggiornato", group.getId(), group.getName());
    }

    /**
     * Elimina un gruppo di destinatari (AC 1).
     */
    @Transactional
    public void deleteGroup(UUID id) {
        RecipientGroup group = recipientGroups.findById(id)
                .orElseThrow(() -> new RecipientGroupNotFoundException(id));
        recipientGroups.delete(group);
        log.info("Gruppo destinatari {} ({}) eliminato", id, group.getName());
    }

    /**
     * Risolve i destinatari effettivi appartenenti al gruppo con filtro esclusioni (AC 3, ADR-007).
     */
    @Transactional(readOnly = true)
    public List<ResolvedRecipientView> resolveRecipients(UUID groupId, Set<UUID> excludedIds) {
        RecipientGroup group = recipientGroups.findById(groupId)
                .orElseThrow(() -> new RecipientGroupNotFoundException(groupId));
        return resolveRecipients(group, excludedIds);
    }

    /**
     * Restituisce i destinatari selezionabili per la composizione a mano (OPT o Operatori).
     */
    @Transactional(readOnly = true)
    public List<AvailableRecipientChoice> getAvailableRecipients(RecipientGroupType targetType) {
        if (targetType == RecipientGroupType.OPT) {
            return organizationQueries.findAllOpts().stream()
                    .sorted(Comparator.comparing(OrganizationView::name, String.CASE_INSENSITIVE_ORDER))
                    .map(opt -> new AvailableRecipientChoice(
                            opt.id(),
                            opt.name(),
                            opt.category(),
                            opt.municipality()))
                    .toList();
        } else {
            return identityQueries.findActiveOperators().stream()
                    .sorted(Comparator.comparing(OperatorAccountView::displayName, String.CASE_INSENSITIVE_ORDER))
                    .map(op -> new AvailableRecipientChoice(
                            op.id(),
                            op.displayName(),
                            op.operatorType(),
                            null))
                    .toList();
        }
    }

    /**
     * Restituisce le tipologie disponibili per il filtro (AC 2).
     */
    @Transactional(readOnly = true)
    public List<String> getAvailableTypologies(RecipientGroupType targetType) {
        Set<String> typologies = new LinkedHashSet<>();
        if (targetType == RecipientGroupType.OPT) {
            typologies.addAll(DEFAULT_OPT_TYPOLOGIES);
            organizationQueries.findAllOpts().forEach(opt -> {
                if (opt.category() != null && !opt.category().isBlank()) {
                    typologies.add(opt.category().trim());
                }
            });
        } else {
            typologies.addAll(DEFAULT_OPERATOR_TYPOLOGIES);
            identityQueries.findActiveOperators().forEach(op -> {
                if (op.operatorType() != null && !op.operatorType().isBlank()) {
                    typologies.add(op.operatorType().trim());
                }
            });
        }
        return new ArrayList<>(typologies);
    }

    /**
     * Tipologie selezionabili come filtro per ciascuna tipologia di destinatari (AC 2):
     * il form aggiorna le scelte quando l'operatore cambia tipologia di destinatari.
     */
    @Transactional(readOnly = true)
    public Map<RecipientGroupType, List<String>> getAvailableTypologiesByTarget() {
        Map<RecipientGroupType, List<String>> result = new EnumMap<>(RecipientGroupType.class);
        for (RecipientGroupType type : RecipientGroupType.values()) {
            result.put(type, getAvailableTypologies(type));
        }
        return result;
    }

    /**
     * Quanti destinatari ha oggi ciascuna tipologia, per tipologia di destinatari: il form lo mostra
     * accanto alla tipologia, così il Banco vede subito quanto sarà grande il gruppo.
     *
     * @return per OPT e operatori, il numero di destinatari per tipologia (0 se nessuno)
     */
    @Transactional(readOnly = true)
    public Map<RecipientGroupType, Map<String, Long>> getTypologyCountsByTarget() {
        Map<RecipientGroupType, Map<String, Long>> result = new EnumMap<>(RecipientGroupType.class);
        List<String> optCategories = organizationQueries.findAllOpts().stream().map(OrganizationView::category).toList();
        List<String> operatorTypes = identityQueries.findActiveOperators().stream().map(OperatorAccountView::operatorType).toList();
        result.put(RecipientGroupType.OPT, countByTypology(getAvailableTypologies(RecipientGroupType.OPT), optCategories));
        result.put(RecipientGroupType.OPERATORE, countByTypology(getAvailableTypologies(RecipientGroupType.OPERATORE), operatorTypes));
        return result;
    }

    private static Map<String, Long> countByTypology(List<String> typologies, List<String> values) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String typology : typologies) {
            counts.put(typology, values.stream()
                    .filter(value -> value != null && value.trim().equalsIgnoreCase(typology.trim()))
                    .count());
        }
        return counts;
    }

    /**
     * Destinatari selezionabili a mano per ciascuna tipologia di destinatari (AC 2).
     */
    @Transactional(readOnly = true)
    public Map<RecipientGroupType, List<AvailableRecipientChoice>> getAvailableRecipientsByTarget() {
        Map<RecipientGroupType, List<AvailableRecipientChoice>> result = new EnumMap<>(RecipientGroupType.class);
        for (RecipientGroupType type : RecipientGroupType.values()) {
            result.put(type, getAvailableRecipients(type));
        }
        return result;
    }

    /**
     * Per la composizione a mano tiene solo i destinatari che esistono per la tipologia scelta:
     * un'OPT non finisce in un gruppo di operatori e un identificativo inventato non viene salvato.
     */
    private Set<UUID> validMembers(RecipientGroupType targetType, GroupCompositionType compositionType, Set<UUID> memberIds) {
        if (compositionType != GroupCompositionType.MANUALE) {
            return Set.of();
        }
        Objects.requireNonNull(targetType, "La tipologia destinatari è obbligatoria");
        Set<UUID> valid = new HashSet<>(memberIds != null ? memberIds : Set.of());
        Set<UUID> known = new HashSet<>();
        getAvailableRecipients(targetType).forEach(choice -> known.add(choice.id()));
        valid.retainAll(known);
        if (valid.isEmpty()) {
            throw new IllegalArgumentException("Seleziona almeno un destinatario valido per la tipologia scelta");
        }
        return valid;
    }

    private List<ResolvedRecipientView> resolveRecipients(RecipientGroup group, Set<UUID> excludedIds) {
        Set<UUID> excluded = excludedIds != null ? excludedIds : Set.of();
        List<ResolvedRecipientView> list;

        if (group.getTargetType() == RecipientGroupTarget.OPT) {
            List<OrganizationView> opts = organizationQueries.findAllOpts();
            if (group.getCompositionType() == CompositionMethod.TIPOLOGIA) {
                String filter = group.getFilterTypology();
                list = opts.stream()
                        .filter(opt -> filter != null && opt.category() != null
                                && opt.category().trim().equalsIgnoreCase(filter.trim()))
                        .map(opt -> new ResolvedRecipientView(opt.id(), opt.name(), RecipientGroupType.OPT, opt.municipality()))
                        .toList();
            } else {
                list = opts.stream()
                        .filter(opt -> group.hasMember(opt.id()))
                        .map(opt -> new ResolvedRecipientView(opt.id(), opt.name(), RecipientGroupType.OPT, opt.municipality()))
                        .toList();
            }
        } else {
            List<OperatorAccountView> ops = identityQueries.findActiveOperators();
            if (group.getCompositionType() == CompositionMethod.TIPOLOGIA) {
                String filter = group.getFilterTypology();
                list = ops.stream()
                        .filter(op -> filter != null && op.operatorType() != null
                                && op.operatorType().trim().equalsIgnoreCase(filter.trim()))
                        .map(op -> new ResolvedRecipientView(op.id(), op.displayName(), RecipientGroupType.OPERATORE, op.operatorType()))
                        .toList();
            } else {
                list = ops.stream()
                        .filter(op -> group.hasMember(op.id()))
                        .map(op -> new ResolvedRecipientView(op.id(), op.displayName(), RecipientGroupType.OPERATORE, op.operatorType()))
                        .toList();
            }
        }

        if (excluded.isEmpty()) {
            return list;
        }
        return list.stream()
                .filter(r -> !excluded.contains(r.recipientId()))
                .toList();
    }

    private RecipientGroupSummaryView toSummaryView(RecipientGroup group) {
        int count = resolveRecipients(group, Set.of()).size();
        return new RecipientGroupSummaryView(
                group.getId(),
                group.getName(),
                group.getDescription(),
                toApiTarget(group.getTargetType()),
                toApiComposition(group.getCompositionType()),
                group.getFilterTypology(),
                count
        );
    }

    private static RecipientGroupTarget toDomainTarget(RecipientGroupType targetType) {
        return switch (targetType) {
            case OPT -> RecipientGroupTarget.OPT;
            case OPERATORE -> RecipientGroupTarget.OPERATORE;
        };
    }

    private static RecipientGroupType toApiTarget(RecipientGroupTarget targetType) {
        return switch (targetType) {
            case OPT -> RecipientGroupType.OPT;
            case OPERATORE -> RecipientGroupType.OPERATORE;
        };
    }

    private static CompositionMethod toDomainComposition(GroupCompositionType compositionType) {
        return switch (compositionType) {
            case TIPOLOGIA -> CompositionMethod.TIPOLOGIA;
            case MANUALE -> CompositionMethod.MANUALE;
        };
    }

    private static GroupCompositionType toApiComposition(CompositionMethod compositionType) {
        return switch (compositionType) {
            case TIPOLOGIA -> GroupCompositionType.TIPOLOGIA;
            case MANUALE -> GroupCompositionType.MANUALE;
        };
    }
}