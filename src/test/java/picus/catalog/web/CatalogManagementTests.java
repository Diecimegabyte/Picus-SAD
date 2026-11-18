package picus.catalog.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import picus.catalog.api.CatalogQueryService;
import picus.catalog.application.CatalogManagementService;
import picus.catalog.application.MeasureManagementView;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CatalogManagementTests {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CatalogManagementService catalogManagementService;

    @Autowired
    CatalogQueryService catalogQueryService;

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void startsWithTheTwelveConfiguredMeasures() {
        assertThat(catalogQueryService.activeMeasures())
            .hasSize(12)
            .extracting(measure -> measure.name())
            .containsExactlyInAnyOrder(
                "Accoglienza e ascolto",
                "Informazione, consulenza e orientamento",
                "Accompagnamento ai servizi",
                "Sostegno psicologico",
                "Educativa alimentare",
                "Gestione del bilancio familiare",
                "Sostegno scolastico",
                "Sostegno educativo agli adulti",
                "Orientamento alla ricerca di lavoro",
                "Prima assistenza medica",
                "Tutela legale",
                "Altro da definire");
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void bancoCanOpenCatalogAndCreateAndEditForms() throws Exception {
        mockMvc.perform(get("/banco/catalog"))
            .andExpect(status().isOk())
            .andExpect(view().name("catalog/index"));

        mockMvc.perform(get("/banco/catalog/new"))
            .andExpect(status().isOk())
            .andExpect(view().name("catalog/measure-form"));

        mockMvc.perform(get("/banco/catalog/{id}/edit", catalogQueryService.activeMeasures().get(0).id()))
            .andExpect(status().isOk())
            .andExpect(view().name("catalog/measure-form"));
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void bancoCanCreateEditAndDeactivateMeasuresAndAuditChanges() throws Exception {
        mockMvc.perform(post("/banco/catalog")
                .with(csrf())
                .param("name", "Supporto sperimentale")
                .param("description", "Descrizione iniziale")
                .param("typology", "Personalizzata"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/banco/catalog"));

        MeasureManagementView created = findMeasure("Supporto sperimentale");
        assertThat(created.active()).isTrue();
        assertThat(created.lastModifiedBy()).isEqualTo("operatore-banco");
        assertThat(created.lastModifiedAt()).isNotNull();
        assertThat(catalogQueryService.activeMeasures())
            .extracting(measure -> measure.name())
            .contains("Supporto sperimentale");

        mockMvc.perform(post("/banco/catalog/{id}", created.id())
                .with(csrf())
                .param("name", created.name())
                .param("description", "Descrizione aggiornata")
                .param("typology", "Aggiornata"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/banco/catalog"));

        MeasureManagementView updated = asBanco(() -> catalogManagementService.findForManagement(created.id()));
        assertThat(updated.description()).isEqualTo("Descrizione aggiornata");
        assertThat(updated.typology()).isEqualTo("Aggiornata");
        assertThat(updated.lastModifiedBy()).isEqualTo("operatore-banco");
        assertThat(updated.lastModifiedAt()).isAfterOrEqualTo(created.lastModifiedAt());

        mockMvc.perform(post("/banco/catalog/{id}/deactivate", created.id())
                .with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/banco/catalog"));

        assertThat(asBanco(() -> catalogManagementService.findForManagement(created.id())).active()).isFalse();
        assertThat(catalogQueryService.activeMeasures())
            .extracting(measure -> measure.name())
            .doesNotContain("Supporto sperimentale");
        // findById resta valido per le misure disattivate: le richieste e le offerte già esistenti ne mostrano il nome.
        assertThat(catalogQueryService.findById(created.id())).isPresent();
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void bancoCanEditAnExistingStandardMeasure() throws Exception {
        var standardMeasure = catalogQueryService.activeMeasures().stream()
            .filter(measure -> measure.name().equals("Accoglienza e ascolto"))
            .findFirst()
            .orElseThrow();

        mockMvc.perform(post("/banco/catalog/{id}", standardMeasure.id())
                .with(csrf())
                .param("name", standardMeasure.name())
                .param("description", "Descrizione aggiornata")
                .param("typology", "Tipo aggiornato"))
            .andExpect(status().is3xxRedirection());

        MeasureManagementView updated = asBanco(() -> catalogManagementService.findForManagement(standardMeasure.id()));
        assertThat(updated.description()).isEqualTo("Descrizione aggiornata");
        assertThat(updated.typology()).isEqualTo("Tipo aggiornato");
        assertThat(updated.lastModifiedBy()).isEqualTo("operatore-banco");
    }

    @Test
    @WithMockUser(roles = "OPERATORE_OPT")
    void catalogManagementIsRestrictedToBanco() throws Exception {
        mockMvc.perform(get("/banco/catalog"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "operatore-opt", roles = "OPERATORE_BANCO")
    void serviceRejectsNonBancoAccountsEvenWithForgedAuthority() {
        // L'account reale è un Operatore OPT: il servizio verifica il ruolo da identity.api, non dall'URL.
        assertThatThrownBy(() -> catalogManagementService.createMeasure("Misura abusiva", "", "Altro"))
            .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void duplicateNameIsRejectedIgnoringCase() throws Exception {
        mockMvc.perform(post("/banco/catalog")
                .with(csrf())
                .param("name", "accoglienza e ascolto")
                .param("description", "")
                .param("typology", "Ministeriale"))
            .andExpect(status().isOk())
            .andExpect(view().name("catalog/measure-form"));
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void unknownMeasureShowsCatalogNotFoundPage() throws Exception {
        mockMvc.perform(get("/banco/catalog/{id}/edit", java.util.UUID.randomUUID()))
            .andExpect(status().isNotFound())
            .andExpect(view().name("catalog/not-found"));
    }

    @Test
    void newMeasureIsImmediatelyOfferableByOptsAndDeactivatedOneIsNot() throws Exception {
        // QS-08: la misura del Banco è selezionabile subito, senza riavvio; disattivata non lo è più.
        var banco = user("operatore-banco").roles("OPERATORE_BANCO");
        var opt = user("operatore-opt").roles("OPERATORE_OPT");
        mockMvc.perform(post("/banco/catalog").with(banco).with(csrf())
                .param("name", "Misura QS-08").param("description", "").param("typology", "Personalizzata"))
            .andExpect(redirectedUrl("/banco/catalog"));
        var created = catalogQueryService.activeMeasures().stream()
            .filter(measure -> measure.name().equals("Misura QS-08")).findFirst().orElseThrow();

        mockMvc.perform(get("/opt/measures/new").with(opt))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Misura QS-08")));

        mockMvc.perform(post("/banco/catalog/{id}/deactivate", created.id()).with(banco).with(csrf()))
            .andExpect(redirectedUrl("/banco/catalog"));
        mockMvc.perform(get("/opt/measures/new").with(opt))
            .andExpect(content().string(not(containsString("Misura QS-08"))));
        mockMvc.perform(post("/opt/measures").with(opt).with(csrf())
                .param("measureId", created.id().toString()).param("slotRows[0].day", "MONDAY").param("slotRows[0].start", "08:00").param("slotRows[0].end", "13:00"))
            .andExpect(result -> assertThat(result.getResponse().getRedirectedUrl()).isNotEqualTo("/opt/measures"));
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void bancoCanReactivateADeactivatedMeasure() throws Exception {
        var measure = catalogQueryService.activeMeasures().get(0);
        mockMvc.perform(post("/banco/catalog/{id}/deactivate", measure.id()).with(csrf()))
            .andExpect(redirectedUrl("/banco/catalog"));
        assertThat(catalogQueryService.activeMeasures())
            .extracting(item -> item.name())
            .doesNotContain(measure.name());

        mockMvc.perform(post("/banco/catalog/{id}/reactivate", measure.id()).with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/banco/catalog"));

        assertThat(asBanco(() -> catalogManagementService.findForManagement(measure.id())).active()).isTrue();
        assertThat(catalogQueryService.activeMeasures())
            .extracting(item -> item.name())
            .contains(measure.name());
    }

    @Test
    void onlyBancoCanReactivateMeasures() throws Exception {
        var banco = user("operatore-banco").roles("OPERATORE_BANCO");
        var opt = user("operatore-opt").roles("OPERATORE_OPT");
        var measure = catalogQueryService.activeMeasures().get(0);
        mockMvc.perform(post("/banco/catalog/{id}/deactivate", measure.id()).with(banco).with(csrf()))
            .andExpect(redirectedUrl("/banco/catalog"));

        mockMvc.perform(post("/banco/catalog/{id}/reactivate", measure.id()).with(opt).with(csrf()))
            .andExpect(status().isForbidden());

        assertThat(asBanco(() -> catalogManagementService.findForManagement(measure.id())).active()).isFalse();
    }

    @Test
    @WithMockUser(username = "operatore-banco", roles = "OPERATORE_BANCO")
    void catalogListShowsLastModifiedDateToTheMinute() throws Exception {
        mockMvc.perform(post("/banco/catalog")
                .with(csrf())
                .param("name", "Misura con data")
                .param("description", "")
                .param("typology", "Personalizzata"))
            .andExpect(redirectedUrl("/banco/catalog"));
        MeasureManagementView created = findMeasure("Misura con data");

        String html = mockMvc.perform(get("/banco/catalog"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        assertThat(html)
            .contains(created.lastModifiedLabel())
            .doesNotContain(created.lastModifiedAt().toString())
            .containsPattern("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}");
    }

    private MeasureManagementView findMeasure(String name) {
        return asBanco(catalogManagementService::managementMeasures).stream()
            .filter(measure -> measure.name().equals(name))
            .findFirst()
            .orElseThrow();
    }

    /** MockMvc svuota il SecurityContext dopo ogni richiesta: le letture dirette dal servizio lo reimpostano. */
    private static <T> T asBanco(Supplier<T> action) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            "operatore-banco", null, List.of(new SimpleGrantedAuthority("ROLE_OPERATORE_BANCO"))));
        return action.get();
    }
}
