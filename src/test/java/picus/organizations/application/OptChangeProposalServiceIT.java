package picus.organizations.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import picus.organizations.api.OptActorContextProvider;
import picus.organizations.domain.Organization;
import picus.organizations.domain.OrganizationKind;
import picus.organizations.domain.OrganizationRepository;
import picus.organizations.domain.ProposalStatus;

@SpringBootTest
@Transactional
class OptChangeProposalServiceIT {

    @Autowired
    private OptChangeProposalService proposalService;

    @Autowired
    private OrganizationRepository organizations;

    @MockitoBean
    private OptActorContextProvider actorContext;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void asUser(String username, String role, UUID organizationId) {
        var auth = new UsernamePasswordAuthenticationToken(
                username,
                "password",
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
        when(actorContext.currentOptOrganizationId()).thenReturn(Optional.ofNullable(organizationId));
        when(actorContext.currentAccountId()).thenReturn(Optional.of(UUID.randomUUID()));
    }

    @Test
    void propostaInAttesaNonCambiaAnagrafica() {
        Organization alpha = organizations.save(new Organization(
                "OPT Alpha", "063049", "Napoli", "Via Vecchia 1", "CFALPHA01", "Mario Rossi", OrganizationKind.OPT));
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());

        UUID proposalId = proposalService.proposeUpdate("Via Nuova 99", "Giulia Bianchi", "0811234567");

        Organization reloaded = organizations.findById(alpha.getId()).orElseThrow();
        assertThat(reloaded.getAddress()).isEqualTo("Via Vecchia 1");
        assertThat(reloaded.getContactPerson()).isEqualTo("Mario Rossi");
        assertThat(reloaded.getContacts()).isNull();

        assertThat(proposalService.currentOptProfile().pendingProposal())
                .isPresent()
                .get()
                .extracting(OrganizationChangeProposalView::id, OrganizationChangeProposalView::status)
                .containsExactly(proposalId, ProposalStatus.IN_ATTESA);
    }

    @Test
    void propostaApprovataDalBancoAggiornaAnagrafica() {
        Organization alpha = organizations.save(new Organization(
                "OPT Alpha", "063049", "Napoli", "Via Vecchia 1", "CFALPHA01", "Mario Rossi", OrganizationKind.OPT));
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());
        UUID proposalId = proposalService.proposeUpdate("Via Nuova 99", "Giulia Bianchi", "0811234567");

        asUser("banco.op", "OPERATORE_BANCO", null);
        proposalService.approve(proposalId);

        Organization reloaded = organizations.findById(alpha.getId()).orElseThrow();
        assertThat(reloaded.getName()).isEqualTo("OPT Alpha");
        assertThat(reloaded.getTaxCode()).isEqualTo("CFALPHA01");
        assertThat(reloaded.getMunicipalityCode()).isEqualTo("063049");
        assertThat(reloaded.getAddress()).isEqualTo("Via Nuova 99");
        assertThat(reloaded.getContactPerson()).isEqualTo("Giulia Bianchi");
        assertThat(reloaded.getContacts()).isEqualTo("0811234567");
        assertThat(reloaded.getUpdatedBy()).isEqualTo("banco.op");
        assertThat(reloaded.getUpdatedAt()).isNotNull();
    }

    @Test
    void propostaRifiutataConMotivoNonCambiaAnagrafica() {
        Organization alpha = organizations.save(new Organization(
                "OPT Alpha", "063049", "Napoli", "Via Vecchia 1", "CFALPHA01", "Mario Rossi", OrganizationKind.OPT));
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());
        UUID proposalId = proposalService.proposeUpdate("Via Errata 0", "Giulia Bianchi", "0811234567");

        asUser("admin.op", "AMMINISTRATORE_ACCOUNT", null);
        proposalService.reject(proposalId, "Indirizzo civico inesistente");

        Organization reloaded = organizations.findById(alpha.getId()).orElseThrow();
        assertThat(reloaded.getAddress()).isEqualTo("Via Vecchia 1");
        assertThat(reloaded.getContactPerson()).isEqualTo("Mario Rossi");
        assertThat(reloaded.getContacts()).isNull();

        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());
        OptProfileView profile = proposalService.currentOptProfile();
        assertThat(profile.pendingProposal()).isEmpty();
        assertThat(profile.lastReviewedProposal())
                .isPresent()
                .get()
                .extracting(OrganizationChangeProposalView::status, OrganizationChangeProposalView::rejectionReason)
                .containsExactly(ProposalStatus.RIFIUTATA, "Indirizzo civico inesistente");
    }

    @Test
    void optNonPuoProporreModificheAdAltraOpt() {
        Organization alpha = organizations.save(new Organization(
                "OPT Alpha", "063049", "Napoli", "Via Alpha", "CFALPHA01", "Mario Rossi", OrganizationKind.OPT));
        Organization beta = organizations.save(new Organization(
                "OPT Beta", "063060", "Pozzuoli", "Via Beta", "CFBETA02", "Luca Verdi", OrganizationKind.OPT));
        asUser("opt.alpha", "OPERATORE_OPT", alpha.getId());

        assertThatThrownBy(() ->
                proposalService.proposeUpdateFor(beta.getId(), "Via Hacker", "Altro", "000"))
                .isInstanceOf(AccessDeniedException.class);
    }
}