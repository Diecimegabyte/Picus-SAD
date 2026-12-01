package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.thymeleaf.context.Context;
import org.thymeleaf.context.IExpressionContext;
import org.thymeleaf.linkbuilder.StandardLinkBuilder;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import picus.communications.api.CommunicationInboxQueryService;
import picus.reporting.api.QuarterlySheetReminderQueryService;
import picus.requests.api.PendingWorkQueryService;

/**
 * Sul telefono il menu laterale è nascosto: ogni voce dell'area deve restare raggiungibile dalla barra in basso,
 * direttamente o da «Altro» (revisione della PR #207, criterio della #149 sulle funzioni raggiungibili da telefono).
 */
class MobileMenuTests {

    @ParameterizedTest
    @ValueSource(strings = {"ROLE_OPERATORE_OPT", "ROLE_OPERATORE_BANCO", "ROLE_OPERATORE_PAGATO_DAL_BANCO", "ROLE_AMMINISTRATORE_ACCOUNT"})
    void everyAreaLinkIsReachableFromTheBottomBar(String role) {
        ShellModelAdvice advice = advice();
        var principal = new UsernamePasswordAuthenticationToken("utente", "x", List.of(new SimpleGrantedAuthority(role)));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/");
        ShellModelAdvice.Area area = advice.shellArea(principal, request);

        Context context = new Context(Locale.ITALIAN);
        context.setVariable("shellArea", area);
        context.setVariable("shellUser", advice.shellUser(principal));
        context.setVariable("shellBadges", Map.of());
        context.setVariable("trail", area.label());
        String html = templateEngine().process("fragments/layout", Set.of("header"), context);
        String tabbar = html.substring(html.indexOf("<nav class=\"tabbar\""));
        tabbar = tabbar.substring(0, tabbar.indexOf("</nav>"));

        for (ShellModelAdvice.Link link : area.links()) {
            assertThat(tabbar).as("voce %s raggiungibile dalla barra del telefono", link.path())
                .contains("href=\"" + link.path() + "\"");
        }
        if (!area.more().isEmpty()) {
            assertThat(tabbar).contains("class=\"tab-more\"").contains("Altro");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"ROLE_OPERATORE_OPT", "ROLE_OPERATORE_BANCO"})
    void otherHighlightsAPageOutsideTheBarAndSumsItsCounters(String role) {
        ShellModelAdvice advice = advice();
        var principal = new UsernamePasswordAuthenticationToken("utente", "x", List.of(new SimpleGrantedAuthority(role)));
        ShellModelAdvice.Area home = advice.shellArea(principal, new MockHttpServletRequest("GET", "/"));
        ShellModelAdvice.Link outside = home.more().get(0);

        ShellModelAdvice.Area there = advice.shellArea(principal, new MockHttpServletRequest("GET", outside.path()));

        assertThat(there.currentInMore()).isTrue();
        assertThat(there.moreBadgeTotal(Map.of(outside.path(), 3L, home.tabs().get(0).path(), 5L))).isEqualTo(3);
        assertThat(there.moreBadgeTotal(null)).isZero();
    }

    private static ShellModelAdvice advice() {
        var beans = new StaticListableBeanFactory();
        return new ShellModelAdvice(
            beans.getBeanProvider(PendingWorkQueryService.class),
            beans.getBeanProvider(CommunicationInboxQueryService.class),
            beans.getBeanProvider(QuarterlySheetReminderQueryService.class));
    }

    private static SpringTemplateEngine templateEngine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding(StandardCharsets.UTF_8.name());
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        engine.setLinkBuilder(new StandardLinkBuilder() {
            @Override
            protected String computeContextPath(IExpressionContext context, String base, Map<String, Object> parameters) {
                return "";
            }
        });
        return engine;
    }
}
