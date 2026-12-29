package me.zombie_striker.qg;

import me.zombie_striker.customitemmanager.MaterialStorageTest;
import me.zombie_striker.qg.boundingbox.SlimeBoundingBoxTest;
import me.zombie_striker.qg.config.MiscYMLTest;
import me.zombie_striker.qg.editor.ListFieldTest;
import me.zombie_striker.qg.guns.AssembledGunTest;
import me.zombie_striker.qg.handlers.GunDamageHandlerTest;
import me.zombie_striker.qg.registration.RegistrationManagerTest;
import me.zombie_striker.qg.state.PlayerStateManagerTest;
import me.zombie_striker.qg.utils.LocalUtilsTest;

import java.util.Objects;

/**
 * Run this main class with target/test-classes, target/classes and the project's
 * test dependencies on the classpath. No Minecraft server or assertion flags are needed.
 */
public final class FoundationRegressionSuite {
    private FoundationRegressionSuite() {
    }

    public static void main(String[] args) throws Exception {
        RegistrationManagerTest.run();
        GithubUpdaterTest.run();
        MaterialStorageTest.run();
        SlimeBoundingBoxTest.run();
        PlayerStateManagerTest.run();
        MiscYMLTest.run();
        LocalUtilsTest.run();
        GunDamageHandlerTest.run();
        ListFieldTest.run();
        AssembledGunTest.run();
    }

    public static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
    }

    public static void equal(Object expected, Object actual, String description) {
        check(Objects.equals(expected, actual),
                description + ": expected <" + expected + "> but was <" + actual + ">");
    }

    public static void same(Object expected, Object actual, String description) {
        check(expected == actual, description + ": expected the same instance");
    }
}
