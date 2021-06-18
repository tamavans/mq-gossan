package es.gossan.mq.core.exceptions;

public class BusinessException extends BusinessInternalException {

    /**
     * 
     */
    private static final long serialVersionUID = -1923003313843580811L;

    public BusinessException(String cause, Throwable th) {
        super(cause, th);
    }

}
