package es.gossan.mq.app.error;

public enum ErrorMQBuilder {

    create;

    public ErrorMQDTO from(Class<?> clazz, Throwable th) {
        StringBuilder message = new StringBuilder();

        if (th.getCause() != null)
            message.append(th.getCause().getClass().getSimpleName());

        if (message.length() > 0)
            message.append(" - ");

        message.append(th.getMessage());

        return from(clazz, message.toString());
    }

    public ErrorMQDTO from(Class<?> clazz, String message) {
        return new ErrorMQDTO(clazz.getSimpleName(), message);
    }
}
