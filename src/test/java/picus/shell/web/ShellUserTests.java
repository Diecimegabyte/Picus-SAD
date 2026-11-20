package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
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
    void shellUserCarriesTheRoleLabel() {
        var principal = new UsernamePasswordAuthenticationToken("mrossi", "x",
            List.of(new SimpleGrantedAuthority("ROLE_OPERATORE_BANCO")));

        ShellModelAdvice.User user = advice().shellUser(principal);

        assertThat(user).isEqualTo(new ShellModelAdvice.User("mrossi", "MR", "Banco"));
    }

    @Test
    void shellUserIsNullWithoutPrincipal() {
        assertThat(advice().shellUser(null)).isNull();
    }

    @Test
    void badgesKeepOnlyTheNonZeroCountsOfTheUsersArea() {
        var principal = new UsernamePasswordAuthenticationToken("mrossi", "x",
            List.of(new SimpleGrantedAuthority("ROLE_OPERATORE_OPT")));
        PendingWorkQueryService service = () -> new PendingWork(0, 0, 2);
        var beans = new StaticListableBeanFactory();
        beans.addBean("pendingWork", service);

        Map<String, Long> badges = new ShellModelAdvice(beans.getBeanProvider(PendingWorkQueryService.class))
            .shellBadges(principal);

        assertThat(badges).containsExactly(Map.entry("/opt/notifications", 2L));
    }

    private static ShellModelAdvice advice() {
        return new ShellModelAdvice(new StaticListableBeanFactory().getBeanProvider(PendingWorkQueryService.class));
    }
}
