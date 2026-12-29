package me.zombie_striker.qg.editor;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.customitemmanager.OLD_ItemFact;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.armor.ArmorObject;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.utils.CustomModelData;
import me.zombie_striker.qg.utils.ErrorReporter;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * An item file being edited. Nothing changes for other players until it is saved.
 */
public final class ItemDraft {
    private static final int MAX_UNDO = 100;

    private final String id = UUID.randomUUID().toString().substring(0, 8);
    private final ItemKind kind;
    private final String name;
    private final File file;
    /** Items are read from files, so the preview is too. */
    private final File previewFile;
    private final Deque<String> history = new ArrayDeque<>();
    private YamlConfiguration saved;
    private YamlConfiguration config;
    private CustomBaseObject preview;
    private int revision;

    private ItemDraft(ItemKind kind, String name, File file) {
        this.kind = kind;
        this.name = name;
        this.file = file;
        this.previewFile = new File(QAMain.getInstance().getDataFolder(), "editor/" + id + ".yml");
    }

    /**
     * @return A draft of the item, or null if it doesn't come from a file.
     */
    static ItemDraft open(ItemKind kind, String name) {
        File file = kind.findFile(name);
        if (file == null) return null;
        ItemDraft draft = new ItemDraft(kind, name, file);
        draft.saved = YamlConfiguration.loadConfiguration(file);
        draft.config = YamlConfiguration.loadConfiguration(file);
        return draft.build() ? draft : null;
    }

    Object get(String path) {
        return config.get(path);
    }

    /**
     * Changes a value and builds the preview again. Changes that make the item invalid are undone.
     *
     * @param value the new value, or null to use the default.
     * @return Whether the item is still valid.
     */
    boolean set(String path, Object value) {
        if (Objects.equals(config.get(path), value)) return true;
        history.push(config.saveToString());
        if (history.size() > MAX_UNDO) history.removeLast();
        config.set(path, value);
        if (build()) return true;
        undo();
        return false;
    }

    boolean canUndo() {
        return !history.isEmpty();
    }

    void undo() {
        if (history.isEmpty()) return;
        YamlConfiguration previous = new YamlConfiguration();
        try {
            previous.loadFromString(history.pop());
        } catch (InvalidConfigurationException e) {
            ErrorReporter.report("undoing a change in the editor", e);
            return;
        }
        config = previous;
        build();
    }

    private boolean build() {
        try {
            Files.createDirectories(previewFile.getParentFile().toPath());
            config.save(previewFile);
        } catch (IOException e) {
            ErrorReporter.report("creating the preview of the editor", e);
            return false;
        }
        CustomBaseObject built = kind.read(previewFile);
        if (built == null) return false;
        preview = built;
        revision++;
        return true;
    }

    boolean isChanged(String path) {
        return !Objects.equals(saved.get(path), config.get(path));
    }

    boolean isChanged() {
        return !saved.saveToString().equals(config.saveToString());
    }

    Object getSaved(String path) {
        return saved.get(path);
    }

    /**
     * Writes the file and loads the items again, so everything that uses this one is updated.
     */
    void save() throws IOException {
        MaterialStorage storage = preview.getItemData();
        CustomBaseObject other = QualityArmory.getCustomItem(storage);
        if (other != null && !other.getName().equalsIgnoreCase(name))
            config.set("variant", ItemCreator.nextVariant(storage.getMat(), storage.getData()));
        ItemCreator.markAsEdited(config);
        config.save(file);
        saved = YamlConfiguration.loadConfiguration(file);
        QAMain.getInstance().reloadItems();
        build();
    }

    /**
     * Deletes the temporary file.
     */
    void close() {
        if (!previewFile.delete()) previewFile.deleteOnExit();
    }

    /**
     * @return The item with the current values.
     */
    public CustomBaseObject getPreview() {
        return preview;
    }

    /**
     * @return How the item looks with the current values. It only works as an icon.
     */
    ItemStack createIcon() {
        MaterialStorage storage = preview.getItemData();
        ItemStack item = new ItemStack(storage.getMat() == null ? Material.STONE : storage.getMat());
        CustomModelData.setOrDurability(item, storage.getData());
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        List<String> lore = new ArrayList<>(preview.getCustomLore());
        if (preview instanceof Gun)
            lore.addAll(Gun.getGunLore((Gun) preview, null, ((Gun) preview).getMaxBullets()));
        if (preview instanceof ArmorObject) {
            lore.addAll(OLD_ItemFact.getArmorLore((ArmorObject) preview));
            ((ArmorObject) preview).applyTo(meta);
        }
        meta.setDisplayName(preview.getDisplayName());
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public ItemKind getKind() {
        return kind;
    }

    public String getName() {
        return name;
    }

    /**
     * @return A text that is different for each draft.
     */
    String getId() {
        return id;
    }

    /**
     * @return A number that is different after each change.
     */
    int getRevision() {
        return revision;
    }
}
