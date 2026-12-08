package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import picus.communications.api.CommunicationInboxQueryService;
import picus.requests.api.PendingWork;
import picus.requests.api.PendingWorkQueryService;

class ShellUserTests {

    @Test
    void initialsAreTheFirstTwoLettersOfASingleName() {
        assertThat(ShellModelAdvice.initialsOf("mrossi")).isEqualTo("MR");
    }

    @Test
    void initialsAreTheFirstLettersOfTheTwoPartsOfADottedName() {
        assertThat(ShellModelAdvice.initialsOf("mario.rossi")).isEqualTo("MR");
    }

    @Test
    void shellUserCarriesTheRoleLabelAndAGreeting() {
        var principal = new UsernamePasswordAuthenticationToken("mrossi", "x",
            List.of(new SimpleGrantedAuthority("ROLE_OPERATORE_BANCO")));

        ShellModelAdvice.User user = advice().shellUser(principal);

        assertThat(user.name()).isEqualTo("mrossi");
        assertThat(user.initials()).isEqualTo("MR");
        assertThat(user.roleLabel()).isEqualTo("Banco");
        assertThat(user.greeting()).isIn("Buongiorno", "Buon pomeriggio", "Buonasera");
    }

    @Test
    void greetingFollowsTheHourOfTheDay() {
        assertThat(ShellModelAdvice.greetingFor(4)).isEqualTo("Buonasera");
        assertThat(ShellModelAdvice.greetingFor(5)).isEqualTo("Buongiorno");
        assertThat(ShellModelAdvice.greetingFor(13)).isEqualTo("Buongiorno");
        assertThat(ShellModelAdvice.greetingFor(14)).isEqualTo("Buon pomeriggio");
        assertThat(ShellModelAdvice.greetingFor(17)).isEqualTo("Buon pomeriggio");
        assertThat(ShellModelAdvice.greetingFor(18)).isEqualTo("Buonasera");
        assertThat(ShellModelAdvice.greetingFor(0)).isEqualTo("Buonasera");
    }

    @Test
    void shellUserIsNullWithoutPrincipal() {
        assertThat(advice().shellUser(null)).isNull();
    }

    @Test
    void badgesKeepOnlyTheNonZeroCountsOfTheUsersArea() {
        var principal = new UsernamePasswordAuthenticationToken("mrossi", "x",
            List.of(new SimpleGrantedAuthority("ROLE_OPERATORE_OPT")));
        PendingWorkQueryService service = () -> new PendingWork(0, 0, 2, 0, 0);
        CommunicationInboxQueryService inbox = () -> 3;
        var beans = new StaticListableBeanFactory();
        beans.addBean("pendingWork", service);
        beans.addBean("inbox", inbox);

        Map<String, Long> badges = new ShellModelAdvice(beans.getBeanProvider(PendingWorkQueryService.class),
                beans.getBeanProvider(CommunicationInboxQueryService.class))
            .shellBadges(principal);

        assertThat(badges).containsOnly(Map.entry("/opt/notifications", 2L), Map.entry("/communications", 3L));
    }

    @Test
    void menuShowsAlsoTheCountsAModulePutsInThePage() {
        var principal = new UsernamePasswordAuthenticationToken("operatore-banco", "x",
            List.of(new SimpleGrantedAuthority("ROLE_OPERATORE_BANCO")));
        var beans = new StaticListableBeanFactory();
        beans.addBean("pendingWork", (PendingWorkQueryService) () -> new PendingWork(1, 0, 0, 0, 0));

        ShellModelAdvice advice = new ShellModelAdvice(beans.getBeanProvider(PendingWorkQueryService.class),
            beans.getBeanProvider(CommunicationInboxQueryService.class));
        ShellModelAdvice.Area area = advice.shellArea(principal, new MockHttpServletRequest("GET", "/banco"));
        Map<String, Long> fromAModule = Map.of("/banco/reporting/sheets", 3L, "/banco/catalog", 0L, "/opt/requests", 5L);

        // Zero e voci di altre aree non si mostrano; senza contatori dei moduli restano quelli dello shell.
        assertThat(area.badges(advice.shellBadges(principal), fromAModule))
            .containsOnly(Map.entry("/banco/requests", 1L), Map.entry("/banco/reporting/sheets", 3L));
        assertThat(area.badges(advice.shellBadges(principal), null)).containsOnly(Map.entry("/banco/requests", 1L));
    }

    @Test
    void bancoAndAdminMenusExposeTheirAuditActivityPages() {
        var bancoPrincipal = new UsernamePasswordAuthenticationToken("operatore-banco", "x",
            List.of(new SimpleGrantedAuthority("ROLE_OPERATORE_BANCO")));
        ShellModelAdvice.Area bancoArea = advice().shellArea(bancoPrincipal,
            new MockHttpServletRequest("GET", "/banco/activity"));
        assertThat(bancoArea.links()).extracting(ShellModelAdvice.Link::path).contains("/banco/activity");
        assertThat(bancoArea.currentPath()).isEqualTo("/banco/activity");

        var adminPrincipal = new UsernamePasswordAuthenticationToken("amministratore-account", "x",
            List.of(new SimpleGrantedAuthority("ROLE_AMMINISTRATORE_ACCOUNT")));
        ShellModelAdvice.Area adminArea = advice().shellArea(adminPrincipal,
            new MockHttpServletRequest("GET", "/admin/activity"));
        assertThat(adminArea.links()).extracting(ShellModelAdvice.Link::path).contains("/admin/activity");
        assertThat(adminArea.currentPath()).isEqualTo("/admin/activity");
    }

    private static ShellModelAdvice advice() {
        var beans = new StaticListableBeanFactory();
        return new ShellModelAdvice(beans.getBeanProvider(PendingWorkQueryService.class),
            beans.getBeanProvider(CommunicationInboxQueryService.class));
    }
}
