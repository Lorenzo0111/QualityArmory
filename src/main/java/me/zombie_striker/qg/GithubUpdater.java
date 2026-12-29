package me.zombie_striker.qg;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.zombie_striker.qg.utils.ErrorReporter;
import me.zombie_striker.qg.utils.FoliaRunnable;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Downloads new GitHub releases to the server's update folder, so they are installed on the next restart.
 * New major versions are only announced, since they can need manual changes.
 */
public class GithubUpdater {
    private static final int TIMEOUT_MILLIS = 15000;
    private static final Pattern VERSION = Pattern.compile("\\d+(?:\\.\\d+)*");

    private final QAMain plugin;
    private final String repository;
    private final String jarName;

    public GithubUpdater(QAMain plugin, String author, String project, String jarName) {
        this.plugin = plugin;
        this.repository = author + "/" + project;
        this.jarName = jarName;
    }

    /**
     * Checks for updates without blocking the server.
     */
    public void checkAsync() {
        if (plugin.getDescription().getVersion().endsWith("SNAPSHOT")) {
            plugin.getLogger().info("[Updater] You are using a BETA version of the plugin. Updater is disabled, please check updates manually.");
            return;
        }

        FoliaRunnable.runTaskAsync(plugin, this::check);
    }

    private void check() {
        String tag;
        try {
            tag = this.fetchLatestTag();
        } catch (IOException | RuntimeException e) {
            // GitHub is unreachable or rate limited
            return;
        }

        try {
            int[] current = parseVersion(plugin.getDescription().getVersion());
            int[] latest = parseVersion(tag);
            if (compare(latest, current) <= 0) return;

            if (latest[0] != current[0]) {
                plugin.getLogger().info("[Updater] " + tag + " is available. It is a new major version, so it has to be installed manually: https://github.com/"
                        + repository + "/releases/latest");
                return;
            }

            plugin.getLogger().info("[Updater] Found a new version: " + tag + ". Downloading it now.");
            this.download(tag);
        } catch (IOException | RuntimeException e) {
            ErrorReporter.report("downloading the update", e);
        }
    }

    private String fetchLatestTag() throws IOException {
        URLConnection connection = this.open("https://api.github.com/repos/" + repository + "/releases/latest");
        try (Reader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
            JsonObject release = new JsonParser().parse(reader).getAsJsonObject();
            return release.get("tag_name").getAsString();
        }
    }

    private void download(String tag) throws IOException {
        if (plugin.getServer().getUpdateFolder().isEmpty()) {
            plugin.getLogger().warning("[Updater] The update folder is disabled in bukkit.yml, please install " + tag + " manually.");
            return;
        }

        File updateFolder = plugin.getServer().getUpdateFolderFile();
        Files.createDirectories(updateFolder.toPath());
        // The server replaces the plugin with the file of the same name in the update folder
        File target = new File(updateFolder, plugin.getPluginFile().getName());
        File partial = new File(updateFolder, target.getName() + ".part");

        try {
            URLConnection connection = this.open("https://github.com/" + repository + "/releases/download/" + tag + "/" + jarName);
            try (InputStream in = connection.getInputStream()) {
                Files.copy(in, partial.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            try (JarFile jar = new JarFile(partial)) {
                if (jar.getEntry("plugin.yml") == null)
                    throw new IOException("The downloaded file is not a plugin");
            }

            Files.move(partial.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            plugin.getLogger().info("[Updater] " + tag + " will be installed on the next restart.");
        } finally {
            Files.deleteIfExists(partial.toPath());
        }
    }

    private URLConnection open(String url) throws IOException {
        URLConnection connection = new URL(url).openConnection();
        connection.setConnectTimeout(TIMEOUT_MILLIS);
        connection.setReadTimeout(TIMEOUT_MILLIS);
        return connection;
    }

    /**
     * @return The numbers of a version such as {@code 2.2.10} or {@code v2.2.10}.
     */
    static int[] parseVersion(String version) {
        Matcher matcher = VERSION.matcher(version);
        if (!matcher.find())
            throw new IllegalArgumentException("Unknown version format: " + version);
        String[] parts = matcher.group().split("\\.");
        int[] numbers = new int[parts.length];
        for (int i = 0; i < parts.length; i++)
            numbers[i] = Integer.parseInt(parts[i]);
        return numbers;
    }

    static int compare(int[] first, int[] second) {
        for (int i = 0; i < Math.max(first.length, second.length); i++) {
            int difference = Integer.compare(i < first.length ? first[i] : 0, i < second.length ? second[i] : 0);
            if (difference != 0) return difference;
        }
        return 0;
    }
}
