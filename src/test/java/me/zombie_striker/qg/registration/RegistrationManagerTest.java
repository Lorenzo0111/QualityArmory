package me.zombie_striker.qg.registration;

import static me.zombie_striker.qg.FoundationRegressionSuite.check;
import static me.zombie_striker.qg.FoundationRegressionSuite.equal;
import static me.zombie_striker.qg.FoundationRegressionSuite.same;

public final class RegistrationManagerTest {
    public static void run() {
        RegistrationManager<Object> registry = new RegistrationManager<>();
        Object first = new Object();
        Object second = new Object();
        Object replacement = new Object();

        registry.registerAll();
        check(!registry.isRegistered("custom"), "an empty batch should not register anything");
        check(registry.get("custom") == null, "unknown names have no handler");
        registry.register("custom", first);
        same(first, registry.get("custom"), "a single registration is available by name");

        registry.registerAll(new Registration<>("custom", first), new Registration<>("other", second),
                new Registration<>("custom", replacement));
        same(replacement, registry.get("custom"), "the last registration of a name wins");
        same(second, registry.get("other"), "a batch also registers distinct names");
        equal(2, registry.getItems().size(), "replacement does not create another entry");
        check(!registry.isRegistered("Custom"), "lookup uses the registered name exactly");

        registry.unregister("missing");
        same(replacement, registry.get("custom"), "removing an unknown name has no effect");
        registry.unregister("custom");
        registry.unregister("custom");
        check(!registry.isRegistered("custom"), "a removed name is no longer registered");
        check(registry.get("custom") == null, "a removed record cannot be looked up");
        same(second, registry.get("other"), "removal leaves other entries alone");
    }
}
