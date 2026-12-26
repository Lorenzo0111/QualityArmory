package me.zombie_striker.qg.editor;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.regex.Pattern;

/**
 * Creates item files from others.
 */
final class ItemCreator {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_]{1,32}");

    private ItemCreator() {
    }

    /**
     * @return Whether an item can have this name: it is free, and valid as the name of a file.
     */
    static boolean isNameFree(ItemKind kind, String name) {
        return NAME.matcher(name).matches() && QualityArmory.getCustomItemByName(name) == null
                && !new File(kind.getFolder(), name + ".yml").exists();
    }

    /**
     * Copies an item with another name. The copy uses the same model, and is told apart by its variant.
     *
     * @return Whether the item was copied. Items without a file can't be.
     */
    static boolean copy(ItemKind kind, CustomBaseObject source, String name) throws IOException {
        File file = kind.findFile(source.getName());
        if (file == null) return false;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        config.set("name", name);
        config.set("display-name", "&6" + name);
        config.set("variant", nextVariant(source.getItemData().getMat(), source.getItemData().getData()));
        markAsEdited(config);
        config.save(new File(kind.getFolder(), name + ".yml"));
        QAMain.getInstance().reloadItems();
        return true;
    }

    static int nextVariant(Material material, int data) {
        int variant = 1;
        while (QualityArmory.getCustomItem(MaterialStorage.getMS(material, data, variant)) != null)
            variant++;
        return variant;
    }

    /**
     * Stops updates of the default files from changing this one.
     */
    static void markAsEdited(YamlConfiguration config) {
        config.set("last-modified-by-qa", null);
        config.set("allow-user-modifications", true);
    }
}
