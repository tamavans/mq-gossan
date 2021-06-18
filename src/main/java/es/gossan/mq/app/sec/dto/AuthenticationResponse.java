package es.gossan.mq.app.sec.dto;

import java.io.Serializable;

public class AuthenticationResponse implements Serializable {

    /**
     * serial uid
     */
    private static final long serialVersionUID = -3124389956332020740L;

    private final String token;

    public AuthenticationResponse(String token) {
        this.token = token;
    }

    public String getToken() {
        return this.token;
    }
}
