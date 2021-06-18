package es.gossan.mq.app.sec.dto;

import java.util.List;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;

import es.gossan.common.utils.conn.ConnectionProfile;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GossanUser implements UserDetails, CredentialsContainer {

    /**
     *   
     */
    private static final long serialVersionUID = -2325715464468326210L;

    @Getter
    @Setter
    private String username;

    @Getter
    @Setter
    private String password;

    @Getter
    @Setter
    private boolean enabled;

    @Getter
    @Setter
    private boolean accountNonExpired;

    @Getter
    @Setter
    private boolean credentialsNonExpired;

    @Getter
    @Setter
    private boolean accountNonLocked;

    @Getter
    @Setter
    private String personalName;

    @Getter
    @Setter
    private ConnectionProfile connectionProfile;

    @Getter
    @Setter
    private List<GrantedAuthority> authorities;

    @Override
    public void eraseCredentials() {
        password = "";
        authorities = AuthorityUtils.NO_AUTHORITIES;
    }

}
