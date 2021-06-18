package es.gossan.mq.config.sec;

import java.io.Serializable;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.conn.ConnectionProfile;
import es.gossan.mq.app.sec.dto.GossanUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

@Component
public class JwtTokenUtil implements Serializable {

    private static final long serialVersionUID = -8274977624596374577L;

    public String getUsernameFromToken(String token) {
        String username;
        try {
            final Claims claims = getClaimsFromToken(token);
            username = claims.getSubject();
        } catch (Exception e) {
            username = null;
        }
        return username;
    }

    public Date getCreatedDateFromToken(String token) {
        Date created;
        try {
            final Claims claims = getClaimsFromToken(token);
            created = new Date((Long) claims.get(Constantes.Securty.Jwt.CLAIM_KEY_CREATED));
        } catch (Exception e) {
            created = null;
        }
        return created;
    }

    public Date getExpirationDateFromToken(String token) {
        Date expiration;
        try {
            final Claims claims = getClaimsFromToken(token);
            expiration = claims.getExpiration();
        } catch (Exception e) {
            expiration = null;
        }
        return expiration;
    }

    private Claims getClaimsFromToken(String token) {
        Claims claims;
        try {
            claims = Jwts.parser().setSigningKey(Constantes.Securty.Jwt.SECURITY_KEY).parseClaimsJws(token).getBody();
        } catch (Exception e) {
            claims = null;
        }
        return claims;
    }

    private Boolean isTokenExpired(String token) {
        final Date expiration = getExpirationDateFromToken(token);
        return expiration.before(new Date());
    }

    private Boolean isCreatedBeforeLastPasswordReset(Date created, Date lastPasswordReset) {
        return (lastPasswordReset != null && created.before(lastPasswordReset));
    }

    public String generateToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();

        claims.put(Constantes.Securty.Jwt.CLAIM_KEY_USERNAME, userDetails.getUsername());

        if (userDetails instanceof GossanUser)
            claims.put(Constantes.Securty.Jwt.CLAIM_KEY_PROFILE, ((GossanUser) userDetails).getConnectionProfile().name());

        if (userDetails.getAuthorities() != null && !userDetails.getAuthorities().isEmpty()) {
            claims.put(Constantes.Securty.Jwt.CLAIM_KEY_AUTHS,
                    userDetails.getAuthorities().stream().map(auth -> auth.getAuthority()).collect(Collectors.toList()));
        }

        final Date createdDate = new Date();
        claims.put(Constantes.Securty.Jwt.CLAIM_KEY_CREATED, createdDate);

        return doGenerateToken(claims);
    }

    public GossanUser getGossanUser(String token) {
        GossanUser user = null;
        try {
            final Claims claims = getClaimsFromToken(token);
            user = GossanUser.builder().accountNonExpired(!isTokenExpired(token)).accountNonLocked(true).credentialsNonExpired(true)
                    .username(claims.getSubject())

                    .password(null)

                    .enabled(true)

                    .personalName(claims.getSubject())

                    .connectionProfile(ConnectionProfile.inverse((String) claims.get(Constantes.Securty.Jwt.CLAIM_KEY_PROFILE)))

                    .authorities(AuthorityUtils.NO_AUTHORITIES).build();

            @SuppressWarnings("unchecked")
            List<String> list = (List<String>) claims.get(Constantes.Securty.Jwt.CLAIM_KEY_AUTHS, List.class);
            if (list != null && !list.isEmpty()) {
                user.setAuthorities(AuthorityUtils.createAuthorityList(list.toArray(new String[list.size()])));
            }

        } catch (Exception e) {
            user = null;
        }
        return user;
    }

    private String doGenerateToken(Map<String, Object> claims) {
        final Date createdDate = (Date) claims.get(Constantes.Securty.Jwt.CLAIM_KEY_CREATED);
        final Date expirationDate = new Date(createdDate.getTime() + Constantes.Securty.Jwt.LIMIT_EXPIRATION * 1000);

        System.out.println("doGenerateToken " + createdDate);

        return Jwts.builder().setClaims(claims).setExpiration(expirationDate).signWith(SignatureAlgorithm.HS512, Constantes.Securty.Jwt.SECURITY_KEY)
                .compact();
    }

    public Boolean canTokenBeRefreshed(String token, Date lastPasswordReset) {
        final Date created = getCreatedDateFromToken(token);
        return !isCreatedBeforeLastPasswordReset(created, lastPasswordReset) && (!isTokenExpired(token));
    }

    public String refreshToken(String token) {
        String refreshedToken;
        try {
            final Claims claims = getClaimsFromToken(token);
            claims.put(Constantes.Securty.Jwt.CLAIM_KEY_CREATED, new Date());
            refreshedToken = doGenerateToken(claims);
        } catch (Exception e) {
            refreshedToken = null;
        }
        return refreshedToken;
    }

    public Boolean validateToken(String token) {
        return !isTokenExpired(token);
    }
}