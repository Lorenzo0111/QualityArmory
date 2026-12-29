package me.zombie_striker.qg.handlers;

import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

import java.lang.reflect.Proxy;
import java.util.function.Consumer;

import static me.zombie_striker.qg.FoundationRegressionSuite.check;
import static me.zombie_striker.qg.FoundationRegressionSuite.equal;

/** Plates are worn by the {@code onHit} of the damage, so it must only run when a player is really hurt. */
public final class GunDamageHandlerTest {
    private static final GunDamageHandler HANDLER = new GunDamageHandler();

    public static void run() {
        equal(1, hits(event -> { }), "damage that goes through is a hit");
        equal(0, hits(event -> event.setCancelled(true)), "cancelled damage is not a hit");
        equal(0, hits(event -> event.setDamage(0)), "removed damage is not a hit");
        damageWithoutAnEventIsNotAHit();
        nestedDamageKeepsTheOuterHit();
        failedDamageLeavesNothingPending();
    }

    private static int hits(Consumer<EntityDamageEvent> plugin) {
        int[] hits = new int[1];
        Damageable[] target = new Damageable[1];
        target[0] = target(() -> {
            fire(target[0], plugin);
            // Reported twice: it is still one hit
            fire(target[0], plugin);
        });
        GunDamageHandler.damage(target[0], 5, null, true, () -> hits[0]++);
        fire(target[0], event -> { });
        check(!GunDamageHandler.isWeaponDamage(), "the weapon damage ended");
        return hits[0];
    }

    private static void damageWithoutAnEventIsNotAHit() {
        int[] hits = new int[1];
        Damageable invulnerable = target(() -> { });
        GunDamageHandler.damage(invulnerable, 5, null, true, () -> hits[0]++);
        fire(invulnerable, event -> { });
        equal(0, hits[0], "later damage must not count for a bullet that did nothing");
    }

    private static void nestedDamageKeepsTheOuterHit() {
        int[] hits = new int[2];
        Damageable[] targets = new Damageable[2];
        targets[1] = target(() -> fire(targets[1], event -> { }));
        targets[0] = target(() -> {
            GunDamageHandler.damage(targets[1], 1, null, false);
            GunDamageHandler.damage(targets[1], 1, null, true, () -> hits[1]++);
            equal(0, hits[0], "damage to something else is not a hit");
            fire(targets[0], event -> { });
        });
        GunDamageHandler.damage(targets[0], 5, null, true, () -> hits[0]++);
        equal(1, hits[0], "the outer hit survives damage caused meanwhile");
        equal(1, hits[1], "nested hits are counted too");
    }

    private static void failedDamageLeavesNothingPending() {
        int[] hits = new int[1];
        Damageable broken = target(() -> {
            throw new IllegalStateException("broken plugin");
        });
        try {
            GunDamageHandler.damage(broken, 5, null, true, () -> hits[0]++);
            check(false, "the exception is not hidden");
        } catch (IllegalStateException expected) {
            fire(broken, event -> { });
        }
        equal(0, hits[0], "a failed hit must not stay pending");
    }

    private static void fire(Entity target, Consumer<EntityDamageEvent> plugin) {
        EntityDamageEvent event = new EntityDamageEvent(target, DamageCause.CUSTOM, null, 5);
        plugin.accept(event);
        HANDLER.onDamageDealt(event);
    }

    private static Damageable target(Runnable onDamage) {
        return (Damageable) Proxy.newProxyInstance(Damageable.class.getClassLoader(), new Class<?>[] {Damageable.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "damage":
                            onDamage.run();
                            return null;
                        case "equals":
                            return proxy == args[0];
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        default:
                            throw new UnsupportedOperationException(method.toString());
                    }
                });
    }
}
