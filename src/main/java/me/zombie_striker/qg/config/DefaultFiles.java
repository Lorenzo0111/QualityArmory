package me.zombie_striker.qg.config;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.utils.CustomModelData;
import me.zombie_striker.qg.utils.ErrorReporter;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Copies the default item files that come inside the jar, listed in {@code defaults/index.txt}.
 */
public final class DefaultFiles {
    private static final String FOLDER = "defaults/";

    private DefaultFiles() {
    }

    /**
     * Creates the missing files. Files that exist are never changed.
     */
    public static void create(QAMain plugin) {
        // Their models only exist in the resourcepacks for 1.14 and later
        if (!CustomModelData.SUPPORTED) return;
        try (InputStream index = plugin.getResource(FOLDER + "index.txt");
             BufferedReader reader = new BufferedReader(new InputStreamReader(index, StandardCharsets.UTF_8))) {
            String path;
            while ((path = reader.readLine()) != null)
                if (!path.trim().isEmpty())
                    copy(plugin, path.trim());
        } catch (IOException e) {
            ErrorReporter.report("creating the default item files", e);
        }
    }

    private static void copy(QAMain plugin, String path) throws IOException {
        File target = new File(plugin.getDataFolder(), path);
        if (target.exists()) return;
        Files.createDirectories(target.getParentFile().toPath());
        try (InputStream source = plugin.getResource(FOLDER + path)) {
            if (source == null) throw new IOException("Missing " + path);
            Files.copy(source, target.toPath());
        }
    }
}
