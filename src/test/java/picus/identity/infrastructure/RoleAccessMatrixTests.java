package picus.identity.infrastructure;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import picus.identity.api.UserRole;

@SpringBootTest
@AutoConfigureMockMvc
class RoleAccessMatrixTests {
    @Autowired MockMvc mvc;

    static Stream<Arguments> matrix() {
        return Stream.of(UserRole.values()).flatMap(role -> Stream.of(
            Arguments.of(role, "/opt", role == UserRole.OPERATORE_OPT),
            Arguments.of(role, "/banco", role == UserRole.OPERATORE_BANCO),
            Arguments.of(role, "/operatore", role == UserRole.OPERATORE_PAGATO_DAL_BANCO),
            Arguments.of(role, "/admin", role == UserRole.AMMINISTRATORE_ACCOUNT)));
    }

    @ParameterizedTest(name = "{0} -> {1}: consentito={2}")
    @MethodSource("matrix")
    void eachRoleCanOpenOnlyItsOwnArea(UserRole role, String path, boolean allowed) throws Exception {
        String username = switch (role) {
            case OPERATORE_OPT -> "operatore-opt";
            case OPERATORE_PAGATO_DAL_BANCO -> "operatore-pagato-dal-banco";
            default -> "utente";
        };
        mvc.perform(get(path).with(user(username).roles(role.name())))
            .andExpect(allowed ? status().isOk() : status().isForbidden());
    }

    @ParameterizedTest
    @EnumSource(UserRole.class)
    void homeLinksToTheAreaOfEachRole(UserRole role) throws Exception {
        mvc.perform(get("/").with(user("utente").roles(role.name())))
            .andExpect(status().isOk()).andExpect(content().string(containsString("href=\"" + areaOf(role) + "\"")));
    }

    @ParameterizedTest
    @EnumSource(UserRole.class)
    void changePasswordPageIsOpenToEveryRole(UserRole role) throws Exception {
        mvc.perform(get("/account/password").with(user("utente").roles(role.name())))
            .andExpect(status().isOk());
    }

    @Test
    void loginPageIsPublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    void stylesheetAndFontsArePublic() throws Exception {
        mvc.perform(get("/css/picus.css")).andExpect(status().isOk());
        mvc.perform(get("/fonts/poppins-latin-800-normal.woff2")).andExpect(status().isOk());
    }

    @Test
    void stylesheetIsServedWhilePasswordChangeIsRequired() throws Exception {
        mvc.perform(get("/css/picus.css").with(user("utente").authorities(
                new SimpleGrantedAuthority("ROLE_OPERATORE_OPT"),
                new SimpleGrantedAuthority(PasswordChangeRequiredFilter.AUTHORITY))))
            .andExpect(status().isOk());
    }

    @Test
    void headerMarksTheMostSpecificMenuEntryAsCurrent() throws Exception {
        mvc.perform(get("/opt/requests/new").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("href=\"/opt/requests/new\" aria-current=\"page\"")))
            .andExpect(content().string(not(containsString("href=\"/opt/requests\" aria-current=\"page\""))));
    }

    private static String areaOf(UserRole role) {
        return switch (role) {
            case OPERATORE_OPT -> "/opt";
            case OPERATORE_BANCO -> "/banco";
            case OPERATORE_PAGATO_DAL_BANCO -> "/operatore";
            case AMMINISTRATORE_ACCOUNT -> "/admin";
        };
    }

    @Test
    void anonymousUserMustLogIn() throws Exception {
        for (String path : new String[]{"/opt", "/banco", "/operatore", "/admin"}) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        }
    }

    @Test
    void paidOperatorHasOnlyItsPersonalProposalArea() throws Exception {
        for (String path : new String[]{"/operatore/tasks", "/operatore/completed", "/operatore/requests"}) {
            mvc.perform(get(path).with(user("operatore").roles("OPERATORE_PAGATO_DAL_BANCO")))
                .andExpect(status().isForbidden());
        }
        mvc.perform(get("/operatore").with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")))
            .andExpect(status().isOk()).andExpect(content().string(not(containsString("IN_LAVORAZIONE"))));
    }
}
