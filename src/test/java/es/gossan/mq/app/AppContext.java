package es.gossan.mq.app;

import java.util.Map;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import es.gossan.common.utils.conn.ConnectionProfile;
import es.gossan.mq.app.sec.dto.GossanUser;
import es.gossan.mq.core.ActionListener;

@SpringBootTest
public class AppContext {
    @Autowired
    private Map<String, ActionListener> listeners;

    static {
        GossanUser user = GossanUser.builder().accountNonExpired(true).accountNonLocked(true).credentialsNonExpired(true).username("test")

                .password("test")

                .enabled(true)

                .connectionProfile(ConnectionProfile.DEFAULT)

                .authorities(AuthorityUtils.NO_AUTHORITIES).build();
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    public void notEmptyListeners() {
        Assertions.assertThat(listeners).isNotEmpty();
    }

}
