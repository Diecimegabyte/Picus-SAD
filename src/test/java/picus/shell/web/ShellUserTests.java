package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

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

        ShellModelAdvice.User user = new ShellModelAdvice().shellUser(principal);

        assertThat(user).isEqualTo(new ShellModelAdvice.User("mrossi", "MR", "Banco"));
    }

    @Test
    void shellUserIsNullWithoutPrincipal() {
        assertThat(new ShellModelAdvice().shellUser(null)).isNull();
    }
}
