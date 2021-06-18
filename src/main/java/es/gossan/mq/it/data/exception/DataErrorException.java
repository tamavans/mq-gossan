package es.gossan.mq.it.data.exception;

public class DataErrorException extends Exception {

    /**
     * 
     */
    private static final long serialVersionUID = -1925923647999022009L;

    public DataErrorException(String message) {
        super(message);
    }

    public DataErrorException(Throwable throwable) {
        super(throwable);
    }

    public DataErrorException(String cause, Throwable throwable) {
        super(cause, throwable);
    }
}
