package me.zombie_striker.qg.gui.items;

import com.cryptomorin.xseries.XMaterial;
import de.themoep.inventorygui.GuiElementGroup;
import de.themoep.inventorygui.InventoryGui;
import de.themoep.inventorygui.StaticGuiElement;
import me.zombie_striker.qg.gui.ItemCategory;
import me.zombie_striker.qg.gui.MenuManager;
import me.zombie_striker.qg.gui.menus.CraftingItemsMenu;
import me.zombie_striker.qg.gui.menus.ShopItemsMenu;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/**
 * Opens a category of the shop or crafting menu.
 */
public class CategorySelectionItem {
    private static final char TAB_KEY = 'T';

    private final JavaPlugin plugin;
    private final MenuManager menuManager;
    private final ItemCategory category;
    private final boolean isShop;

    public CategorySelectionItem(JavaPlugin plugin, MenuManager menuManager, ItemCategory category, boolean isShop) {
        this.plugin = plugin;
        this.menuManager = menuManager;
        this.category = category;
        this.isShop = isShop;
    }

    /**
     * @return The categories as tabs, shown where the structure of the menu has a {@code T}.
     */
    public static GuiElementGroup createTabs(JavaPlugin plugin, MenuManager menuManager, ItemCategory selected, boolean isShop) {
        GuiElementGroup tabs = new GuiElementGroup(TAB_KEY);
        List<ItemCategory> categories = isShop ? menuManager.getShopCategories() : menuManager.getCraftingCategories();
        for (ItemCategory category : categories)
            tabs.addElement(new CategorySelectionItem(plugin, menuManager, category, isShop).createElement(TAB_KEY, category == selected));
        tabs.setFiller(Icon.of(XMaterial.BLACK_STAINED_GLASS_PANE).name("&r").build());
        return tabs;
    }

    public StaticGuiElement createElement(char slot) {
        return createElement(slot, false);
    }

    private StaticGuiElement createElement(char slot, boolean selected) {
        Icon icon = Icon.of(XMaterial.matchXMaterial(category.getIconType())).name(category.getIconName()).glow(selected);
        if (category.getIconLore() != null)
            icon.lore(category.getIconLore());

        return new StaticGuiElement(slot, icon.build(), click -> {
            if (!selected) open((Player) click.getWhoClicked());
            return true;
        });
    }

    private void open(Player player) {
        // Not closing the previous menu first keeps the cursor where it is
        InventoryGui.clearHistory(player);
        if (isShop)
            new ShopItemsMenu(plugin, menuManager, category).open(player);
        else
            new CraftingItemsMenu(plugin, menuManager, category).open(player);
    }
}
