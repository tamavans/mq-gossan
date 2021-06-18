package es.gossan.mq.core.exceptions;

/**
 * 
 * @author jmsanchez
 *
 */
public class BusinessInternalException extends Exception {

    /**
     * 
     */
    private static final long serialVersionUID = 5387889577673218635L;

    /**
     * @param cause
     * @param th
     */
    public BusinessInternalException(String cause, Throwable th) {
        super(cause, th);
    }

    /**
     * No usar para excepciones internas para no perder la traza.
     * 
     * @param cause
     */
    public BusinessInternalException(String cause) {
        super(cause);
    }

    /**
     * 
     * @param th
     */
    public BusinessInternalException(Throwable th) {
        super(th);
    }
}
