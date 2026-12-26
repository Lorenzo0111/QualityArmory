package me.zombie_striker.qg.items;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.config.MessagesConfig;
import org.bukkit.ChatColor;

import java.util.function.Function;

/**
 * How special an item is, from the most common to the rarest. The names and colors are in the messages file.
 */
public enum Rarity {
    COMMON(messages -> messages.common),
    UNCOMMON(messages -> messages.uncommon),
    RARE(messages -> messages.rare),
    EPIC(messages -> messages.epic),
    LEGENDARY(messages -> messages.legendary),
    MYTHIC(messages -> messages.mythic);

    private final Function<MessagesConfig.Rarities, String> displayName;

    Rarity(Function<MessagesConfig.Rarities, String> displayName) {
        this.displayName = displayName;
    }

    /**
     * @return The rarity with that name, or null if there is none.
     */
    public static Rarity byName(String name) {
        for (Rarity rarity : values())
            if (rarity.name().equalsIgnoreCase(name))
                return rarity;
        return null;
    }

    public String getDisplayName() {
        return displayName.apply(QAMain.getMessages().rarities);
    }

    /**
     * @return The color codes at the start of the display name.
     */
    public String getColor() {
        String name = getDisplayName();
        int end = 0;
        while (end + 1 < name.length() && name.charAt(end) == ChatColor.COLOR_CHAR)
            end += 2;
        return name.substring(0, end);
    }
}
