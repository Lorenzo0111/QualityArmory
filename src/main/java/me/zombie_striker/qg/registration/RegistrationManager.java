package me.zombie_striker.qg.registration;

import java.util.HashMap;

/**
 * Items registered by name, such as the handlers a gun file can refer to.
 * Registering a name again replaces the previous item.
 */
public class RegistrationManager<K> {
    private final HashMap<String, K> items = new HashMap<>();

    public void register(String name, K item) {
        this.items.put(name, item);
    }

    @SafeVarargs
    public final void registerAll(Registration<K>... registrations) {
        for (Registration<K> registration : registrations) {
            this.register(registration.getName(), registration.getItem());
        }
    }

    public K get(String name) {
        return this.items.get(name);
    }

    public HashMap<String, K> getItems() {
        return this.items;
    }

    public void unregister(String name) {
        this.items.remove(name);
    }

    public boolean isRegistered(String name) {
        return this.items.containsKey(name);
    }
}
