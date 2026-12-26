package me.zombie_striker.qg.attachments;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.guns.parts.GunLoadout;
import me.zombie_striker.qg.guns.utils.WeaponType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A place of a gun where one attachment can be mounted. Register more with {@link #register}.
 */
public final class AttachmentSlot {
    private static final Map<String, AttachmentSlot> SLOTS = new LinkedHashMap<>();
    private static final Map<WeaponType, Set<AttachmentSlot>> DEFAULTS = new EnumMap<>(WeaponType.class);

    public static final AttachmentSlot SIGHT = register("sight", messages -> messages.slotSight);
    public static final AttachmentSlot BARREL = register("barrel", messages -> messages.slotBarrel);
    public static final AttachmentSlot UNDERBARREL = register("underbarrel", messages -> messages.slotUnderbarrel);
    public static final AttachmentSlot MAGAZINE = register("magazine", messages -> messages.slotMagazine);
    public static final AttachmentSlot LASER = register("laser", messages -> messages.slotLaser);

    /** Slots for the look of the gun, which every gun has. */
    public static final AttachmentSlot SKIN = registerCosmetic("skin", messages -> messages.slotSkin);
    public static final AttachmentSlot COUNTER = registerCosmetic("counter", messages -> messages.slotCounter);

    static {
        setDefaults(WeaponType.PISTOL, SIGHT, BARREL, MAGAZINE, LASER);
        setDefaults(WeaponType.SMG, SIGHT, BARREL, UNDERBARREL, MAGAZINE, LASER);
        setDefaults(WeaponType.RIFLE, SIGHT, BARREL, UNDERBARREL, MAGAZINE, LASER);
        setDefaults(WeaponType.SHOTGUN, SIGHT, BARREL, UNDERBARREL, MAGAZINE, LASER);
        setDefaults(WeaponType.SNIPER, SIGHT, BARREL, UNDERBARREL, MAGAZINE);
        setDefaults(WeaponType.BIG_GUN, SIGHT, UNDERBARREL, MAGAZINE, LASER);
        setDefaults(WeaponType.LAZER, SIGHT, UNDERBARREL, LASER);
    }

    private final String name;
    private final int index;
    private final Function<MessagesConfig.Attachments, String> displayName;
    private boolean cosmetic;

    private AttachmentSlot(String name, int index, Function<MessagesConfig.Attachments, String> displayName) {
        this.name = name;
        this.index = index;
        this.displayName = displayName;
    }

    /**
     * Adds a slot. Guns get it through {@link #setDefaults} or {@code attachment-slots} in their file.
     */
    public static AttachmentSlot register(String name, Function<MessagesConfig.Attachments, String> displayName) {
        String key = name.toLowerCase(Locale.ROOT);
        if (SLOTS.containsKey(key))
            throw new IllegalArgumentException("The attachment slot " + name + " already exists");
        AttachmentSlot slot = new AttachmentSlot(key, SLOTS.size(), displayName);
        SLOTS.put(key, slot);
        GunLoadout.registerResolver(key, (gun, value) -> {
            Attachment attachment = QAMain.getItemRegistry().getAttachments().get(value);
            return attachment != null && attachment.getSlot() == slot && attachment.fits(gun) ? attachment : null;
        });
        return slot;
    }

    /**
     * Adds a slot that every gun has, for things that don't change how it shoots.
     */
    public static AttachmentSlot registerCosmetic(String name, Function<MessagesConfig.Attachments, String> displayName) {
        AttachmentSlot slot = register(name, displayName);
        slot.cosmetic = true;
        return slot;
    }

    /**
     * @return The slots, followed by those that every gun has.
     */
    public static Set<AttachmentSlot> withCosmetics(Collection<AttachmentSlot> slots) {
        Set<AttachmentSlot> all = new LinkedHashSet<>(slots);
        for (AttachmentSlot slot : SLOTS.values())
            if (slot.cosmetic) all.add(slot);
        return Collections.unmodifiableSet(all);
    }

    /**
     * Sets the slots of the guns that don't have their own.
     */
    public static void setDefaults(WeaponType type, AttachmentSlot... slots) {
        DEFAULTS.put(type, Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(slots))));
    }

    public static Set<AttachmentSlot> getDefaults(WeaponType type) {
        Set<AttachmentSlot> slots = type == null ? null : DEFAULTS.get(type);
        return slots != null ? slots : Collections.emptySet();
    }

    /**
     * @return The slot with that name, or null if there is none.
     */
    public static AttachmentSlot get(String name) {
        return name == null ? null : SLOTS.get(name.toLowerCase(Locale.ROOT));
    }

    public static Collection<AttachmentSlot> values() {
        return Collections.unmodifiableCollection(SLOTS.values());
    }

    public static List<AttachmentSlot> parse(List<String> names, Consumer<String> onUnknown) {
        List<AttachmentSlot> slots = new ArrayList<>();
        for (String name : names) {
            AttachmentSlot slot = get(name);
            if (slot != null)
                slots.add(slot);
            else
                onUnknown.accept(name);
        }
        return slots;
    }

    /**
     * @return The name used in the item files, which is also the key in the {@link GunLoadout}.
     */
    public String getName() {
        return name;
    }

    /**
     * @return Where the resourcepack looks for the model of the attachment in this slot.
     */
    public int getIndex() {
        return index;
    }

    /**
     * @return Whether every gun has this slot, because it doesn't change how they shoot.
     */
    public boolean isCosmetic() {
        return cosmetic;
    }

    public String getDisplayName() {
        return displayName.apply(QAMain.getMessages().attachments);
    }

    @Override
    public String toString() {
        return name;
    }
}
