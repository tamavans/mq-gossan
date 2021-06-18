package es.gossan.mq.test.utils;

import org.springframework.security.core.authority.AuthorityUtils;

import es.gossan.common.utils.conn.ConnectionProfile;
import es.gossan.mq.app.sec.dto.GossanUser;

public enum UserTestHelper {

    build;

    public GossanUser createUser() {
        return GossanUser.builder().accountNonExpired(true).accountNonLocked(true).credentialsNonExpired(true).username("test")

                .password("test")

                .enabled(true)

                .connectionProfile(ConnectionProfile.DEFAULT)

                .authorities(AuthorityUtils.NO_AUTHORITIES).build();
    }
}
