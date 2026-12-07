package picus.requests.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationKind;
import picus.organizations.domain.OrganizationRepository;
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:banco-suggested", "picus.demo.offered-measures=true"})
@AutoConfigureMockMvc
@Transactional
class BancoSuggestedProviderTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired OrganizationRepository organizations;

    // «Altro da definire» è offerta dall'OPT Beta (dichiarazione US-05), dal Centro PICUS e dall'Operatore demo;
    // il primo in ordine di prossimità è l'Operatore demo (Casoria, confinante e prima in ordine alfabetico), perché l'OPT Alpha richiedente (Napoli) è esclusa.
    // I candidati si mostrano solo a richiesta presa in carico: la presa in carico avviene via Banco.
    UUID requestIdInProgress() throws Exception {
        UUID altro = catalog.activeMeasures().stream()
            .filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id();
        UUID id = requests.save(new ServiceRequest(ALPHA, altro, RecipientType.SINGOLO, "Nota di prova")).getId();
        mvc.perform(post("/banco/requests/" + id + "/take-charge")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()))
            .andExpect(status().isFound());
        return id;
    }

    @Test
    void suggestedProviderIsMarkedWithoutFilters() throws Exception {
        mvc.perform(get("/banco/requests/" + requestIdInProgress()).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Suggerito")));
    }

    @Test
    void explainsTheOrderWithProximityLoadAndTheRequestMunicipality() throws Exception {
        mvc.perform(get("/banco/requests/" + requestIdInProgress()).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            // L'OPT Alpha richiedente ha sede a Napoli: è il riferimento della vicinanza, nel testo e sulla mappa.
            .andExpect(content().string(containsString("Ordinati per vicinanza a <strong>Napoli</strong>")))
            // L'Operatore demo del Banco ha sede a Casoria ma copre Napoli: è il suggerito, conta a Napoli e non è
            // «confinante». L'OPT Beta (Pozzuoli) confina.
            .andExpect(content().string(containsString("class=\"l4 richiesta\"")))
            .andExpect(content().string(containsString("Nel comune della richiesta")))
            .andExpect(content().string(containsString("sede: Casoria")))
            .andExpect(content().string(containsString("Comune confinante")))
            .andExpect(content().string(containsString("Nessun appuntamento accettato")))
            .andExpect(content().string(containsString("Da remoto")))
            .andExpect(content().string(containsString("In fondo: ci sono erogatori nella zona della richiesta.")))
            .andExpect(content().string(containsString("ed è già selezionato")));
    }

    @Test
    void filterDoesNotMoveTheSuggestion() throws Exception {
        mvc.perform(get("/banco/requests/" + requestIdInProgress()).param("tipo", "CENTRO_PICUS")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            // Id fisso del Centro PICUS demo (DemoProvidersInitializer): la riga filtrata è davvero presente.
            .andExpect(content().string(containsString("value=\"44444444-4444-4444-4444-444444444444\"")))
            // Nessuna riga porta l'etichetta: «Suggerito» resta solo nella spiegazione dell'ordine.
            .andExpect(content().string(not(containsString("suggerito-badge"))))
            // Il suggerito non è tra i risultati: la pagina non dice che è già selezionato.
            .andExpect(content().string(not(containsString("ed è già selezionato"))));
    }

    @Test
    void mapLinkShowsOnlyTheCandidatesTheMapCountsThere() throws Exception {
        UUID id = requestIdInProgress();
        // L'Operatore demo ha sede a Casoria ma copre Napoli: la mappa lo conta a Napoli, quindi Casoria è vuota.
        mvc.perform(get("/banco/requests/" + id).param("comune", "Casoria")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("0 erogatori su")))
            .andExpect(content().string(containsString("Dalla mappa: erogatori che lavorano a <strong>Casoria</strong>")));
        mvc.perform(get("/banco/requests/" + id).param("comune", "Napoli")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("1 erogatori su")))
            .andExpect(content().string(containsString("sede: Casoria")));
        // La ricerca libera trova ancora l'operatore anche per la sede.
        mvc.perform(get("/banco/requests/" + id).param("q", "Casoria")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("sede: Casoria")));
    }

    @Test
    void whenNoProvidersInZoneCentroPicusIsSuggested() throws Exception {
        // Codice ISTAT assente dalla directory: nessun erogatore è in zona (rank 2 per tutti).
        UUID isolata = UUID.fromString("99999999-9999-9999-9999-999999999999");
        organizations.save(new Organization(isolata, "OPT Isolata", "000000", "Comune isolato",
            "Via remota", "DEMOISOLATA0001", "Referente", OrganizationKind.OPT));

        UUID altro = catalog.activeMeasures().stream()
            .filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id();
        UUID id = requests.save(new ServiceRequest(isolata, altro, RecipientType.SINGOLO, "Richiesta remota")).getId();
        mvc.perform(post("/banco/requests/" + id + "/take-charge")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()))
            .andExpect(status().isFound());

        // Con tutti i candidati a distanza (rank 2), il Centro PICUS deve essere quello Suggerito (US-08b, criterio 3).
        mvc.perform(get("/banco/requests/" + id).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            // Il radio del Centro è quello selezionato, qualunque sia l'ordine degli attributi.
            .andExpect(content().string(org.hamcrest.Matchers.matchesPattern(
                "(?s).*value=\"44444444-4444-4444-4444-444444444444\"[^>]*checked=\"checked\".*")));
    }
}
