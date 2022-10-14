package es.gossan.mq.core;

import java.util.Collections;
import java.util.Hashtable;
import java.util.Map;
import java.util.TreeMap;

public enum CachePool {

    service;

    // key: profile value: (key: usekey, ResourceCache: {value: object, alive: maxtime})
    private Map<String, Map<String, Map<String, ResourceCache>>> map = new Hashtable<>();

    private class ResourceCache {
        private Object value;
        private long alive;
        private CallbackDead callbackDead = null;

        public ResourceCache(Object value, long timeAlive, CallbackDead callbackDead) {
            this.value = value;
            this.alive = System.currentTimeMillis() + timeAlive;
            this.callbackDead = callbackDead;
        }

        public Object getValue() {
            // alive ==0, evito buscar el tiempo.
            if (alive == 0 || System.currentTimeMillis() <= alive) {
                return value;
            }

            return null;
        }

        public void exeCallbackDeal() {
            if (callbackDead != null) {
                callbackDead.setValue(value);
                callbackDead.call();
            }
        }
    }

    public Object getResource(String resourceName, String key) {

        Map<String, Map<String, ResourceCache>> cache = map.get(Context.app.getProfile().name());
        if (cache != null) {
            Map<String, ResourceCache> datos = cache.get(resourceName);
            if (datos != null) {
                ResourceCache resource = datos.get(key);
                if (resource != null) {
                    Object value = resource.getValue();

                    if (value != null) {
                        return value;
                    } else {
                        resource.exeCallbackDeal();
                        datos.remove(key);
                    }
                } else {
                    datos.remove(key);
                }
            }
        }
        return null;
    }

    public void addResource(String resourceName, String key, Object value, long timeAlive) {
        addResource(resourceName, key, value, timeAlive, null);
    }

    public void addResource(String resourceName, String key, Object value, long timeAlive, CallbackDead callbackDead) {
        Map<String, ResourceCache> datos = null;
        String profile = Context.app.getProfile().name();
        Map<String, Map<String, ResourceCache>> cache = map.get(profile);

        if (cache != null) {
            datos = cache.get(resourceName);
            if (datos == null) {
                datos = Collections.synchronizedSortedMap(new TreeMap<>());
                cache.put(resourceName, datos);
            }
        } else {
            cache = new Hashtable<>();
            map.put(profile, cache);
            datos = Collections.synchronizedSortedMap(new TreeMap<>());
            cache.put(resourceName, datos);
        }
        datos.put(key, new ResourceCache(value, timeAlive, callbackDead));
    }

    public void removeResource(String resourceName) {
        Map<String, Map<String, ResourceCache>> cache = map.get(Context.app.getProfile().name());

        if (cache != null && cache.containsKey(resourceName)) {
            cache.remove(resourceName);
        }
    }
}
