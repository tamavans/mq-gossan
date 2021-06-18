package es.gossan.mq.core;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import es.gossan.common.utils.conn.ConnectionProfile;
import es.gossan.mq.app.sec.dto.GossanUser;

public class BasicMQTest {

    @BeforeAll
    public static void setup() {
        System.setProperty("GOSSAN_HOME", "file:/Users/gossan/app/resources/");
    }

    @BeforeEach
    public void setupUser() {
        GossanUser user = GossanUser.builder().accountNonExpired(true).accountNonLocked(true).credentialsNonExpired(true).username("test")

                .password("test")

                .enabled(true)

                .connectionProfile(ConnectionProfile.DEFAULT)

                .authorities(AuthorityUtils.NO_AUTHORITIES).build();
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

}
