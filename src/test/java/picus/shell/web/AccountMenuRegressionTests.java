package picus.shell.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account-menu-regression")
@AutoConfigureMockMvc
class AccountMenuRegressionTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void rendersAccountMenuWithShortAndHundredCharUsernamesAndOverflowSafeCss() throws Exception {
        String longUsername = "u".repeat(100);

        mvc.perform(get("/banco").with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("account-panel")))
            .andExpect(content().string(containsString("operatore-banco")))
            .andExpect(content().string(containsString("/account/password")))
            .andExpect(content().string(containsString("Cambia password")))
            .andExpect(content().string(containsString("/logout")))
            .andExpect(content().string(containsString("Esci")));

        mvc.perform(get("/account/password").with(user(longUsername).roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString(longUsername)))
            .andExpect(content().string(containsString("/account/password")))
            .andExpect(content().string(containsString("Cambia password")))
            .andExpect(content().string(containsString("/logout")))
            .andExpect(content().string(containsString("Esci")));

        mvc.perform(get("/css/picus.css"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("max-width: min(22rem, calc(100vw - 2 * var(--gutter)))")))
            .andExpect(content().string(containsString("overflow-wrap: anywhere")));
    }
}
