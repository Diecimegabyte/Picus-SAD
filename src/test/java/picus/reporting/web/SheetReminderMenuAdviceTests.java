package picus.reporting.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import picus.reporting.application.QuarterlySheetReminderService;

/** Contatore delle schede da sollecitare messo nella pagina da reporting (#211). */
class SheetReminderMenuAdviceTests {

    private final QuarterlySheetReminderService reminders = mock(QuarterlySheetReminderService.class);

    @Test
    void bancoGetsTheCounterOnlyWhenSomeoneIsToRemind() {
        when(reminders.operatorsToRemind()).thenReturn(3L, 0L);

        assertThat(advice(true).menuBadges(user("ROLE_OPERATORE_BANCO"))).isEqualTo(Map.of("/banco/reporting/sheets", 3L));
        assertThat(advice(true).menuBadges(user("ROLE_OPERATORE_BANCO"))).isEmpty();
    }

    @Test
    void otherRolesAndAnonymousNeverAskTheService() {
        assertThat(advice(true).menuBadges(user("ROLE_OPERATORE_OPT"))).isEmpty();
        assertThat(advice(true).menuBadges(user("ROLE_AMMINISTRATORE_ACCOUNT"))).isEmpty();
        assertThat(advice(true).menuBadges(null)).isEmpty();

        verifyNoInteractions(reminders);
    }

    @Test
    void pageOpensWithoutTheCounterWhenItCannotBeComputed() {
        when(reminders.operatorsToRemind()).thenThrow(new IllegalStateException("non disponibile"));

        assertThat(advice(true).menuBadges(user("ROLE_OPERATORE_BANCO"))).isEmpty();
        assertThat(advice(false).menuBadges(user("ROLE_OPERATORE_BANCO"))).isEmpty();
    }

    private SheetReminderMenuAdvice advice(boolean withService) {
        var beans = new StaticListableBeanFactory();
        if (withService) {
            beans.addBean("reminders", reminders);
        }
        return new SheetReminderMenuAdvice(beans.getBeanProvider(QuarterlySheetReminderService.class));
    }

    private static Authentication user(String role) {
        return new UsernamePasswordAuthenticationToken("utente", "x", List.of(new SimpleGrantedAuthority(role)));
    }
}
