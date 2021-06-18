package es.gossan.mq.core.exceptions;

public class RuleIOException extends java.io.IOException {

    /**
     * 
     */
    private static final long serialVersionUID = -4204443599924717778L;

    public RuleIOException(String body) {
        super(body);
    }
}
