package me.zombie_striker.qg.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.nio.file.Files;
import java.nio.file.Path;

import static me.zombie_striker.qg.FoundationRegressionSuite.check;
import static me.zombie_striker.qg.FoundationRegressionSuite.equal;

public final class MiscYMLTest {
    public static void run() throws Exception {
        Path file = Files.createTempFile("qualityarmory-misc", ".yml");
        try {
            MiscYML config = new MiscYML(file.toFile());
            config.setThrowSpeed(2.75);
            config.done();

            YamlConfiguration saved = YamlConfiguration.loadConfiguration(file.toFile());
            equal(2.75, saved.getDouble("throw-speed"), "the speed is persisted under its loader key");
            check(!saved.contains("ThrowSpeed"), "writing the speed must not reintroduce the legacy key");

            MiscYML reloaded = new MiscYML(file.toFile());
            reloaded.setThrowSpeed(0.0);
            reloaded.done();
            equal(0.0, YamlConfiguration.loadConfiguration(file.toFile()).getDouble("throw-speed", -1),
                    "an explicit zero replaces the previous value instead of restoring the default");
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
