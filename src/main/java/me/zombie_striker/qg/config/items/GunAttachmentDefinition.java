package me.zombie_striker.qg.config.items;

import me.zombie_striker.qg.config.system.Config;
import me.zombie_striker.qg.config.system.Section;

import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * An attachment mounted on a slot of a gun: a file in {@code attachments} with a {@code slot}. Files with a
 * {@code base-gun} instead are whole guns, see {@link AttachmentDefinition}.
 */
public class GunAttachmentDefinition extends ItemDefinition {
    @Config
    public String slot;
    /** One of the types of {@link me.zombie_striker.qg.attachments.AttachmentTypes}. */
    @Config
    public String type = "stats";
    /** The model the resourcepack shows on the gun. Null uses the name. */
    @Config
    public String model;
    /** common, uncommon, rare, epic, legendary or mythic. Colors the name. */
    @Config
    public String rarity;
    /** Changes by stat, such as {@code recoil: "-20%"}. See {@link me.zombie_striker.qg.guns.parts.StatModifier}. */
    @Config
    public Map<String, Object> modifiers;
    /** Settings that only some types have. */
    @Config
    public Map<String, Object> options;

    public Fits fits = new Fits();

    @Section
    public static class Fits {
        @Config
        public List<String> weaponTypes;
        @Config
        public List<String> guns;
        @Config
        public List<String> excludedGuns;
    }

    public GunAttachmentDefinition(File file) {
        super(file);
    }
}
