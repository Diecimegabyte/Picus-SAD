package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import picus.identity.domain.UserAccountRepository;

/** Il controllo dell'account attivo salta le risorse statiche, che altrimenti costano una query ciascuna. */
class ActiveAccountFilterTests {

    private final ActiveAccountFilter filter = new ActiveAccountFilter(mock(UserAccountRepository.class));

    @Test
    void staticAssetsSkipTheAccountCheck() {
        for (String path : new String[] {"/css/picus.css", "/js/confirm.js", "/fonts/a.woff2", "/img/logo.webp"}) {
            assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", path))).as(path).isTrue();
        }
    }

    @Test
    void pagesAreStillChecked() {
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/banco"))).isFalse();
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/jsonp"))).isFalse();
    }
}
