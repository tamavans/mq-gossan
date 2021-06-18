package es.gossan.mq.it.connector;

import lombok.Getter;
import lombok.Setter;

public class TokenGosServiceConnector {

    @Setter
    @Getter
    private String url;

    @Setter
    @Getter
    private String token;

    public TokenGosServiceConnector() {
    }

}
