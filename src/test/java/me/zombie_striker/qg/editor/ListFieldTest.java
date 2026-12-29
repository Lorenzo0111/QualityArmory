package me.zombie_striker.qg.editor;

import me.zombie_striker.qg.attachments.AttachmentSlot;
import me.zombie_striker.qg.guns.handling.FireMode;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import static me.zombie_striker.qg.FoundationRegressionSuite.equal;

/** The values a gun uses by default are objects, which can't be read back if they are written to a file. */
public final class ListFieldTest {
    public static void run() throws Exception {
        List<FireMode> modes = Arrays.asList(FireMode.SEMI, FireMode.BURST, FireMode.AUTO);
        List<String> savedModes = saveWithoutLast(modes);
        equal(Arrays.asList("semi", "burst"), savedModes, "default fire modes are saved by name");
        equal(Arrays.asList(FireMode.SEMI, FireMode.BURST),
                FireMode.parse(savedModes, name -> { throw new AssertionError("unknown mode " + name); }),
                "saved fire modes are loaded again");

        List<String> savedSlots = saveWithoutLast(Arrays.asList(AttachmentSlot.SIGHT, AttachmentSlot.BARREL, AttachmentSlot.LASER));
        equal(Arrays.asList("sight", "barrel"), savedSlots, "default attachment slots are saved by name");
        for (String slot : savedSlots)
            equal(slot, String.valueOf(AttachmentSlot.get(slot)), "saved slots are loaded again");

        equal(Arrays.asList("a"), saveWithoutLast(Arrays.asList("a", "b")), "texts of the file stay the same");
        equal(new ArrayList<>(), saveWithoutLast(Arrays.asList("a")), "the only value can be removed");
    }

    private static List<String> saveWithoutLast(Collection<?> values) throws Exception {
        YamlConfiguration written = new YamlConfiguration();
        written.set("values", ListField.withoutLast(values));
        YamlConfiguration read = new YamlConfiguration();
        read.loadFromString(written.saveToString());
        return read.getStringList("values");
    }
}
