package picus.identity.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.web.ServerProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.servlet.server.Session.SessionTrackingMode;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import picus.identity.infrastructure.SecurityConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityHardeningHttpTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ServerProperties serverProperties;

    @Test
    void responsesIncludeHardenedSecurityHeaders() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", SecurityConfiguration.CONTENT_SECURITY_POLICY))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("Permissions-Policy", SecurityConfiguration.PERMISSIONS_POLICY));
    }

    @Test
    void httpsResponsesIncludeStrictTransportSecurityHeader() throws Exception {
        mockMvc.perform(get("/login").with(request -> {
                    request.setScheme("https");
                    request.setSecure(true);
                    return request;
                }))
                .andExpect(status().isOk())
                .andExpect(header().string("Strict-Transport-Security", containsString("max-age=31536000")));
    }

    @Test
    void sessionCookieConfigEnforcesHttpOnlyAndCookieOnlyTracking() {
        var session = serverProperties.getServlet().getSession();
        assertThat(session.getCookie().getHttpOnly()).isTrue();
        assertThat(session.getTrackingModes()).containsExactly(SessionTrackingMode.COOKIE);
    }

    @Test
    void loginMigratesSessionIdToPreventSessionFixation() throws Exception {
        MockHttpSession preAuthSession = new MockHttpSession();
        String initialSessionId = preAuthSession.getId();

        MvcResult result = mockMvc.perform(post("/login")
                        .session(preAuthSession)
                        .with(csrf())
                        .param("username", "operatore-banco")
                        .param("password", "picus-demo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/banco"))
                .andReturn();

        MockHttpSession postAuthSession = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(postAuthSession).isNotNull();
        assertThat(postAuthSession.getId()).isNotEqualTo(initialSessionId);
    }

    @Test
    void thirdConcurrentLoginExpiresOldestSession() throws Exception {
        MockHttpSession session1 = loginAs("operatore-opt");
        MockHttpSession session2 = loginAs("operatore-opt");
        MockHttpSession session3 = loginAs("operatore-opt");

        mockMvc.perform(get("/opt").session(session1))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?expired"));

        mockMvc.perform(get("/opt").session(session2))
                .andExpect(status().isOk());

        mockMvc.perform(get("/opt").session(session3))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedAccessRedirectsToLoginWithoutUrlSessionRewriting() throws Exception {
        MvcResult result = mockMvc.perform(get("/banco"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"))
                .andReturn();

        assertThat(result.getResponse().getRedirectedUrl()).doesNotContain("jsessionid");
    }

    private MockHttpSession loginAs(String username) throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", username)
                        .param("password", "picus-demo"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();
        return session;
    }
}