package es.gossan.mq.core;

import java.util.concurrent.Callable;

public class CallbackDead implements Callable<Void> {
    protected Object value;

    void setValue(Object value) {
        this.value = value;
    }

    public Void call() {
        return null;
    };
}
