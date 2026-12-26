package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.config.GunYMLLoader;
import me.zombie_striker.qg.config.MessagesConfig;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The items that the editor can change.
 */
public enum ItemKind {
    GUN("newGuns", XMaterial.CROSSBOW, messages -> messages.guns, GunYMLLoader::readGun,
            () -> QAMain.getItemRegistry().getGuns().values(), EditorFields.GUN),
    AMMO("ammo", XMaterial.ARROW, messages -> messages.ammo, GunYMLLoader::readAmmo,
            () -> QAMain.getItemRegistry().getAmmo().values(), EditorFields.AMMO),
    ARMOR("armor", XMaterial.IRON_CHESTPLATE, messages -> messages.armor, GunYMLLoader::readArmor,
            () -> QAMain.getItemRegistry().getArmor().values(), EditorFields.ARMOR);

    private final String folder;
    private final XMaterial icon;
    private final Function<MessagesConfig.Editor, String> displayName;
    private final Function<File, ? extends CustomBaseObject> reader;
    private final Supplier<Collection<? extends CustomBaseObject>> items;
    private final List<EditorTab> tabs;

    ItemKind(String folder, XMaterial icon, Function<MessagesConfig.Editor, String> displayName,
             Function<File, ? extends CustomBaseObject> reader, Supplier<Collection<? extends CustomBaseObject>> items, List<EditorTab> tabs) {
        this.folder = folder;
        this.icon = icon;
        this.displayName = displayName;
        this.reader = reader;
        this.items = items;
        this.tabs = tabs;
    }

    /**
     * @return The item of a file, which is not registered. Null if the file is invalid.
     */
    CustomBaseObject read(File file) {
        return reader.apply(file);
    }

    public Collection<? extends CustomBaseObject> getItems() {
        return items.get();
    }

    public List<EditorTab> getTabs() {
        return tabs;
    }

    public XMaterial getIcon() {
        return icon;
    }

    public String getDisplayName() {
        return displayName.apply(QAMain.getMessages().editor);
    }

    File getFolder() {
        return new File(QAMain.getInstance().getDataFolder(), folder);
    }

    /**
     * @return The file that has the item with that name, or null if it comes from somewhere else, such as an addon.
     */
    File findFile(String name) {
        File[] files = getFolder().listFiles((folder, fileName) -> fileName.endsWith(".yml"));
        if (files == null) return null;
        for (File file : files)
            if (name.equalsIgnoreCase(YamlConfiguration.loadConfiguration(file).getString("name")))
                return file;
        return null;
    }
}
