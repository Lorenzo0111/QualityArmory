package me.zombie_striker.qg.registration;

public final class Registration<K> {
    private final String name;
    private final K item;

    public Registration(String name, K item) {
        this.name = name;
        this.item = item;
    }

    public String getName() {
        return name;
    }

    public K getItem() {
        return item;
    }
}
