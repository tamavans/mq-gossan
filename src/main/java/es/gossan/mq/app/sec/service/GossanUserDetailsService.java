package es.gossan.mq.app.sec.service;

import java.io.Serializable;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import es.gossan.common.utils.conn.ConnectionProfile;
import es.gossan.mq.app.sec.dto.GossanUser;

public class GossanUserDetailsService implements UserDetailsService, Serializable {

    /**
     * 
     */
    private static final long serialVersionUID = 190429285586340949L;
    private static String SQL_FIND_USER_BY_USERNAME = "SELECT USERNAME,PASSWORD, DATASOURCE, ENABLED as G_ENABLED, PERSONALNAME FROM USERS WHERE USERNAME = ? ";
    private static String SQL_FIND_AUTHORITY_BY_USERNAME = "SELECT AUTHORITY FROM AUTHORITIES WHERE USERNAME = ? " + " UNION "
            + " SELECT GA.AUTHORITY FROM GROUP_AUTHORITIES GA INNER JOIN GROUP_MEMBERS GM ON (GA.GROUP_ID = GM.GROUP_ID) WHERE GM.USERNAME = ?";

    private JdbcTemplate jdbcTemplate = null;

    private PasswordEncoder passwordEncoder;

    public GossanUserDetailsService(DataSource dataSource, PasswordEncoder passwordEncoder) {
        jdbcTemplate = new JdbcTemplate(dataSource);
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        GossanUser user = jdbcTemplate.query(SQL_FIND_USER_BY_USERNAME, new String[] { username }, (resultSet) -> {

            if (resultSet.next())
                return GossanUser.builder().accountNonExpired(true).accountNonLocked(true).credentialsNonExpired(true)
                        .username(resultSet.getString("USERNAME"))

                        .password(passwordEncoder.encode(resultSet.getString("PASSWORD")))

                        .enabled(resultSet.getInt("G_ENABLED") == 1)

                        .personalName(resultSet.getString("PERSONALNAME"))

                        .connectionProfile(ConnectionProfile.inverse(resultSet.getString("DATASOURCE")))

                        .authorities(AuthorityUtils.NO_AUTHORITIES).build();
            return null;
        });
        if (user != null) {
            List<String> authorities = jdbcTemplate.queryForList(SQL_FIND_AUTHORITY_BY_USERNAME, new String[] { username, username }, String.class);
            if (authorities != null && !authorities.isEmpty())
                user.setAuthorities(AuthorityUtils.createAuthorityList(authorities.toArray(new String[authorities.size()])));
        }

        return user;
    }

}
