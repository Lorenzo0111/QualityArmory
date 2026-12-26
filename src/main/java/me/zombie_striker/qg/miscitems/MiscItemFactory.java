package me.zombie_striker.qg.miscitems;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.config.items.MiscDefinition;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Creates the item of a misc file. Registered by misc type in {@link MiscItemManager}.
 */
@FunctionalInterface
public interface MiscItemFactory {

    CustomBaseObject create(MiscDefinition definition, MaterialStorage storage, String displayName, List<String> lore,
                            ItemStack[] ingredients, int price);
}
