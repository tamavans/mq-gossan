package es.gossan.mq.it.connector;

import java.util.Collections;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import es.gossan.common.utils.Constantes;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.Setter;

public class TokenBeGossanConnector {

    private static final Logger LOGGER = LogManager.getLogger(TokenBeGossanConnector.class);

    @Setter
    private String url;

    @Setter
    private String user;

    @Setter
    private String passwd;

    @Autowired
    private RestTemplate restTemplate;

    private String token;

    public TokenBeGossanConnector() {
    }

    public String urlContextService() {
        return url;
    }

    public String getToken() {
        if (StringUtils.isBlank(token)) {
            loginToken();
        } else {
            try {
                Date exp = Jwts.parser().setSigningKey(Constantes.Securty.Jwt.SECURITY_KEY).parseClaimsJws(token).getBody().getExpiration();

                Date now = new Date();
                GregorianCalendar gc = new GregorianCalendar();
                gc.setTime(exp);
                gc.add(GregorianCalendar.MINUTE, -2);
                if (now.after(gc.getTime())) {
                    loginToken();
                } else {
                    gc.add(GregorianCalendar.MINUTE, -2);
                    if (now.after(gc.getTime())) {
                        refreshToken();
                    }
                }
            } catch (JwtException jwt) {
                loginToken();
            }
        }
        return token;
    }

    private void refreshToken() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.add(Constantes.Header.TOKEN_ID, token);
        try {
            String urlRequest = new StringBuilder(url).append("/refresh").toString();
            ResponseEntity<HashMap<String, Object>> responseEntity = restTemplate.exchange(urlRequest, //
                    HttpMethod.GET, //
                    new HttpEntity<Object>(headers), new ParameterizedTypeReference<HashMap<String, Object>>() {
                    });
            if (responseEntity.getBody() != null && responseEntity.getBody() != null && responseEntity.getBody().containsKey("token"))
                token = (String) responseEntity.getBody().get("token");
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

    private void loginToken() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        try {
            String urlRequest = new StringBuilder(url).append("/login").toString();

            ResponseEntity<HashMap<String, Object>> responseEntity = restTemplate.exchange(urlRequest, //
                    HttpMethod.POST, //
                    new HttpEntity<RequestLoginUser>(new RequestLoginUser(user, passwd), headers),
                    new ParameterizedTypeReference<HashMap<String, Object>>() {
                    });
            if (responseEntity.getBody() != null && responseEntity.getBody() != null && responseEntity.getBody().containsKey("token"))
                token = (String) responseEntity.getBody().get("token");
        } catch (Exception ex) {
            LOGGER.error(ex.getMessage(), ex);
        }
    }

    class RequestLoginUser {

        private String username;
        private String password;

        public RequestLoginUser(String username, String password) {
            this.username = username;
            this.password = password;
        }

        public String getUsername() {
            return username;
        }

        public String getPassword() {
            return password;
        }
    }

}
