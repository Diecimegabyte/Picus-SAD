package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.core.io.ClassPathResource;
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

class AccountMenuRegressionTests {

    @Test
    void rendersAccountMenuTemplateWithShortAndHundredCharUsernames() {
        SpringTemplateEngine engine = templateEngine();
        ShellModelAdvice advice = shellModelAdvice();

        for (String username : List.of("operatore-banco", "u".repeat(100))) {
            var principal = new UsernamePasswordAuthenticationToken(
                username, "x", List.of(new SimpleGrantedAuthority("ROLE_OPERATORE_BANCO")));
            ShellModelAdvice.User shellUser = advice.shellUser(principal);

            Context context = new Context(Locale.ITALIAN);
            context.setVariable("shellUser", shellUser);
            context.setVariable("trail", "La mia area");

            String html = engine.process("fragments/layout", Set.of("header"), context);

            assertThat(html)
                .contains("class=\"account-name\"")
                .contains(username)
                .contains("class=\"account-panel\"")
                .contains("/account/password")
                .contains("Cambia password")
                .contains("/logout")
                .contains("Esci");
        }
    }

    @Test
    void stylesheetDefinesOverflowSafeRulesForAccountMenu() throws Exception {
        String css = new ClassPathResource("static/css/picus.css")
            .getContentAsString(StandardCharsets.UTF_8);

        String accountName = ruleBlock(css, ".account-name");
        assertThat(accountName)
            .containsPattern("max-width\\s*:")
            .containsPattern("overflow\\s*:\\s*hidden")
            .containsPattern("text-overflow\\s*:\\s*ellipsis")
            .containsPattern("white-space\\s*:\\s*nowrap");

        String accountPanel = ruleBlock(css, ".account-panel");
        assertThat(accountPanel)
            .containsPattern("max-width\\s*:\\s*min\\([^;]*100vw[^;]*\\)");

        assertThat(ruleBlock(css, ".account-panel p"))
            .containsPattern("overflow-wrap\\s*:\\s*anywhere");
        assertThat(ruleBlock(css, ".account-panel strong"))
            .containsPattern("overflow-wrap\\s*:\\s*anywhere");
        assertThat(ruleBlock(css, ".desk-greeting"))
            .containsPattern("overflow-wrap\\s*:\\s*anywhere");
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
            protected String computeContextPath(
                    IExpressionContext context, String base, Map<String, Object> parameters) {
                return "";
            }
        });
        return engine;
    }

    private static ShellModelAdvice shellModelAdvice() {
        var beans = new StaticListableBeanFactory();
        return new ShellModelAdvice(
            beans.getBeanProvider(PendingWorkQueryService.class),
            beans.getBeanProvider(CommunicationInboxQueryService.class),
            beans.getBeanProvider(QuarterlySheetReminderQueryService.class));
    }

    private static String ruleBlock(String css, String selector) {
        Pattern pattern = Pattern.compile(
            "(?m)^\\s*" + Pattern.quote(selector) + "\\s*\\{([^}]*)\\}", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(css);
        assertThat(matcher.find())
            .as("Blocco CSS per selettore %s", selector)
            .isTrue();
        return matcher.group(1);
    }
}
