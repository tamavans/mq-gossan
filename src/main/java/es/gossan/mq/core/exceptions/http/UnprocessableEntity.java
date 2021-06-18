package es.gossan.mq.core.exceptions.http;

public class UnprocessableEntity extends RuntimeException {

    /**
     * serial uid
     */
    private static final long serialVersionUID = 1927017506657344809L;

    public UnprocessableEntity(String reason) {
        super(reason);
    }

}
