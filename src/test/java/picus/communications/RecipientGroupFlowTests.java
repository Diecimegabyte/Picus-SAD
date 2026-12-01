package picus.communications;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.api.RecipientGroupQueryService;
import picus.communications.api.RecipientGroupType;
import picus.communications.domain.CompositionMethod;
import picus.communications.domain.RecipientGroup;
import picus.communications.domain.RecipientGroupRepository;
import picus.communications.domain.RecipientGroupTarget;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:comm-flow")
@AutoConfigureMockMvc
@Transactional
class RecipientGroupFlowTests {

    @Autowired MockMvc mvc;
    @Autowired RecipientGroupRepository repository;
    @Autowired IdentityQueryService identityQueries;
    @Autowired RecipientGroupQueryService groupQueries;

    RecipientGroup existingGroup;

    @BeforeEach
    void setUp() {
        existingGroup = repository.save(new RecipientGroup(
            "Gruppo Esistente", "Descrizione", RecipientGroupTarget.OPT, 
            CompositionMethod.TIPOLOGIA, "Parrocchia", null, "banco", null));
    }

    RequestPostProcessor banco() {
        return user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name());
    }

    RequestPostProcessor opt() {
        return user("operatore-opt").roles(UserRole.OPERATORE_OPT.name());
    }

    @Test
    void bancoCanSeeGroupsList() throws Exception {
        mvc.perform(get("/banco/recipient-groups").with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Gruppo Esistente")))
            .andExpect(view().name("communications/groups-list"));
    }

    @Test
    void optCannotSeeGroupsList() throws Exception {
        mvc.perform(get("/banco/recipient-groups").with(opt()))
            .andExpect(status().isForbidden());
    }

    @Test
    void bancoCanCreateGroupForTypology() throws Exception {
        mvc.perform(post("/banco/recipient-groups").with(banco()).with(csrf())
            .param("name", "Nuovo Gruppo Tipologia")
            .param("targetType", "OPT")
            .param("compositionType", "TIPOLOGIA")
            .param("filterTypology", "Comune"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("/banco/recipient-groups/*"));
    }

    @Test
    void bancoCanCreateGroupManual() throws Exception {
        UUID memberId = identityQueries.findActiveOperators().get(0).id();
        mvc.perform(post("/banco/recipient-groups").with(banco()).with(csrf())
            .param("name", "Nuovo Gruppo Manuale")
            .param("targetType", "OPERATORE")
            .param("compositionType", "MANUALE")
            .param("memberIds", memberId.toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(flash().attribute("success", containsString("Nuovo Gruppo Manuale")));
        RecipientGroup saved = repository.findAll().stream()
            .filter(g -> g.getName().equals("Nuovo Gruppo Manuale")).findFirst().orElseThrow();
        org.assertj.core.api.Assertions.assertThat(saved.getMemberIds()).containsExactly(memberId);
    }

    @Test
    void manualGroupWithUnknownRecipientShowsFormError() throws Exception {
        mvc.perform(post("/banco/recipient-groups").with(banco()).with(csrf())
            .param("name", "Gruppo Fantasma")
            .param("targetType", "OPERATORE")
            .param("compositionType", "MANUALE")
            .param("memberIds", UUID.randomUUID().toString()))
            .andExpect(status().isOk())
            .andExpect(view().name("communications/group-form"))
            .andExpect(model().attributeHasErrors("form"))
            .andExpect(content().string(containsString("destinatario valido")));
    }

    @Test
    void duplicateNameIsRejectedOnNameField() throws Exception {
        mvc.perform(post("/banco/recipient-groups").with(banco()).with(csrf())
            .param("name", "gruppo esistente")
            .param("targetType", "OPT")
            .param("compositionType", "TIPOLOGIA")
            .param("filterTypology", "Comune"))
            .andExpect(status().isOk())
            .andExpect(model().attributeHasFieldErrors("form", "name"));
    }

    @Test
    void postWithoutCsrfIsForbidden() throws Exception {
        mvc.perform(post("/banco/recipient-groups/" + existingGroup.getId() + "/delete").with(banco()))
            .andExpect(status().isForbidden());
        org.assertj.core.api.Assertions.assertThat(repository.findById(existingGroup.getId())).isPresent();
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(value = UserRole.class, names = "OPERATORE_BANCO", mode = org.junit.jupiter.params.provider.EnumSource.Mode.EXCLUDE)
    void onlyBancoCanOpenGroups(UserRole role) throws Exception {
        mvc.perform(get("/banco/recipient-groups/" + existingGroup.getId()).with(user("altro").roles(role.name())))
            .andExpect(status().isForbidden());
    }

    @Test
    void optCannotCreateGroup() throws Exception {
        mvc.perform(post("/banco/recipient-groups").with(opt()).with(csrf())
            .param("name", "Intruso")
            .param("targetType", "OPT")
            .param("compositionType", "TIPOLOGIA")
            .param("filterTypology", "Comune"))
            .andExpect(status().isForbidden());
    }

    @Test
    void recipientListsAreTheThirdTabOfCommunications() throws Exception {
        // #149: le liste di destinatari (prima «Gruppi destinatari», voce di menu a parte) sono una scheda delle Comunicazioni.
        mvc.perform(get("/banco/recipient-groups").with(banco()))
            .andExpect(content().string(containsString("href=\"/banco/recipient-groups\" aria-current=\"page\"")))
            .andExpect(content().string(containsString("Liste di destinatari")))
            .andExpect(content().string(containsString("href=\"/banco/communications/sent\"")))
            // La voce di menu accesa è Comunicazioni.
            .andExpect(content().string(containsString("href=\"/banco/communications\" aria-current=\"page\"")));
    }

    @Test
    void createFormOffersChoicesForBothTargetTypes() throws Exception {
        mvc.perform(get("/banco/recipient-groups/new").with(banco()))
            .andExpect(status().isOk())
            .andExpect(model().attribute("isNew", true))
            .andExpect(content().string(containsString("data-target=\"OPT\"")))
            .andExpect(content().string(containsString("data-target=\"OPERATORE\"")))
            .andExpect(content().string(containsString("Protezione Civile")))
            .andExpect(content().string(containsString("/js/recipient-group-form.js")));
    }

    @Test
    void editFormIsPrefilled() throws Exception {
        mvc.perform(get("/banco/recipient-groups/" + existingGroup.getId() + "/edit").with(banco()))
            .andExpect(status().isOk())
            .andExpect(model().attribute("isNew", false))
            .andExpect(content().string(containsString("Gruppo Esistente")));
    }

    @Test
    void detailOfManualGroupListsChosenRecipients() throws Exception {
        UUID alpha = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID beta = UUID.fromString("22222222-2222-2222-2222-222222222222");
        RecipientGroup manual = repository.save(new RecipientGroup(
            "Due OPT", null, RecipientGroupTarget.OPT, CompositionMethod.MANUALE, null, Set.of(alpha, beta), "banco", null));

        mvc.perform(get("/banco/recipient-groups/" + manual.getId()).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Membri (2)")))
            .andExpect(content().string(containsString("Selezione manuale")))
            .andExpect(content().string(containsString("OPT Alpha")))
            .andExpect(content().string(containsString("OPT Beta")))
            .andExpect(content().string(not(containsString("excludeId"))));
    }

    @Test
    void demoGroupsAreReadyToBrowse() throws Exception {
        mvc.perform(get("/banco/recipient-groups").with(banco()))
            .andExpect(content().string(containsString("Parrocchie")))
            .andExpect(content().string(containsString("Protezioni Civili")))
            .andExpect(content().string(containsString("Napoli e Pozzuoli")))
            .andExpect(content().string(containsString("Operatori interni")));

        var parrocchie = groupQueries.findAllGroups().stream()
            .filter(g -> g.name().equals("Parrocchie")).findFirst().orElseThrow();
        org.assertj.core.api.Assertions.assertThat(groupQueries.resolveRecipients(parrocchie.id(), Set.of()))
            .extracting(r -> r.displayName())
            .containsExactlyInAnyOrder("OPT Alpha", "Parrocchia Santa Lucia (demo)", "Parrocchia San Vito (demo)");
        var manual = groupQueries.findAllGroups().stream()
            .filter(g -> g.name().equals("Napoli e Pozzuoli")).findFirst().orElseThrow();
        org.assertj.core.api.Assertions.assertThat(manual.memberCount()).isEqualTo(3);
    }

    @Test
    void formShowsHowManyRecipientsEachTypologyHas() throws Exception {
        mvc.perform(get("/banco/recipient-groups/new").with(banco()))
            .andExpect(content().string(containsString("Parrocchia (3)")))
            .andExpect(content().string(containsString("Protezione Civile (2)")))
            .andExpect(content().string(containsString("Interno (1)")));
    }

    @Test
    void manualSelectionCanBeSearchedAndFilteredByTypology() throws Exception {
        mvc.perform(get("/banco/recipient-groups/new").with(banco()))
            .andExpect(content().string(containsString("data-picker-search")))
            .andExpect(content().string(containsString("data-picker-typology")))
            .andExpect(content().string(containsString("data-typology=\"Parrocchia\"")))
            .andExpect(content().string(containsString("data-search=\"opt alpha napoli\"")));
    }

    @Test
    void detailOfTypologyGroupShowsItsTypologyAndMembers() throws Exception {
        var parrocchie = groupQueries.findAllGroups().stream()
            .filter(g -> g.name().equals("Parrocchie")).findFirst().orElseThrow();
        mvc.perform(get("/banco/recipient-groups/" + parrocchie.id()).with(banco()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Membri (3)")))
            .andExpect(content().string(containsString("Tipologia: Parrocchia")));
    }

    @Test
    void validationErrorOnEmptyName() throws Exception {
        mvc.perform(post("/banco/recipient-groups").with(banco()).with(csrf())
            .param("name", "")
            .param("targetType", "OPT")
            .param("compositionType", "TIPOLOGIA")
            .param("filterTypology", "Comune"))
            .andExpect(status().isOk())
            .andExpect(view().name("communications/group-form"))
            .andExpect(model().attributeHasFieldErrors("form", "name"));
    }

    @Test
    void validationErrorOnMissingFilterForTypology() throws Exception {
        mvc.perform(post("/banco/recipient-groups").with(banco()).with(csrf())
            .param("name", "Errore Filtro")
            .param("targetType", "OPT")
            .param("compositionType", "TIPOLOGIA")
            .param("filterTypology", ""))
            .andExpect(status().isOk())
            .andExpect(model().attributeHasFieldErrors("form", "filterTypology"));
    }

    @Test
    void bancoCanUpdateGroup() throws Exception {
        mvc.perform(post("/banco/recipient-groups/" + existingGroup.getId()).with(banco()).with(csrf())
            .param("name", "Gruppo Aggiornato")
            .param("targetType", "OPT")
            .param("compositionType", "TIPOLOGIA")
            .param("filterTypology", "Comune"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    void bancoCanDeleteGroup() throws Exception {
        mvc.perform(post("/banco/recipient-groups/" + existingGroup.getId() + "/delete").with(banco()).with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/banco/recipient-groups"));
    }

    @Test
    void publicApiResolvesGroupWithPointExclusionsForUs12() {
        UUID alpha = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID beta = UUID.fromString("22222222-2222-2222-2222-222222222222");
        RecipientGroup manual = repository.save(new RecipientGroup(
            "API OPT", null, RecipientGroupTarget.OPT, CompositionMethod.MANUALE, null, Set.of(alpha, beta), "banco", null));

        org.assertj.core.api.Assertions.assertThat(groupQueries.resolveRecipients(manual.getId(), Set.of(beta)))
            .extracting(r -> r.recipientId()).containsExactly(alpha);
        org.assertj.core.api.Assertions.assertThat(groupQueries.resolveRecipients(manual.getId(), null)).hasSize(2);
        org.assertj.core.api.Assertions.assertThat(groupQueries.findGroupById(manual.getId()))
            .hasValueSatisfying(g -> org.assertj.core.api.Assertions.assertThat(g.memberCount()).isEqualTo(2));
        org.assertj.core.api.Assertions.assertThat(groupQueries.findGroupsByTargetType(RecipientGroupType.OPT))
            .extracting(g -> g.name()).contains("API OPT", "Gruppo Esistente");
        org.assertj.core.api.Assertions.assertThat(groupQueries.findAllGroups()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void handleNotFound() throws Exception {
        mvc.perform(get("/banco/recipient-groups/" + UUID.randomUUID()).with(banco()))
            .andExpect(status().isNotFound());
    }
}
