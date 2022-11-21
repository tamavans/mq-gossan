package es.gossan.mq.it.data.exception;

public class RelaunchMessageException extends Exception {

    private static final long serialVersionUID = -3302208900475853827L;

    private final int minutes;

    public RelaunchMessageException(String message, int minutes) {
        super(message);
        this.minutes = minutes;
    }

    public int getMinutes() {
        return minutes;
    }
}
