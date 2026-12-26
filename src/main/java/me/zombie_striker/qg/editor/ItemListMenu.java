package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;
import de.themoep.inventorygui.GuiElementGroup;
import de.themoep.inventorygui.InventoryGui;
import de.themoep.inventorygui.StaticGuiElement;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.gui.items.Icon;
import me.zombie_striker.qg.gui.items.NavigationItem;
import me.zombie_striker.qg.utils.ErrorReporter;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Every item that can be edited or copied.
 */
final class ItemListMenu {
    private static final String[] LAYOUT = {
            "###ttt###",
            "iiiiiiiii",
            "iiiiiiiii",
            "iiiiiiiii",
            "iiiiiiiii",
            "###<r>###"
    };

    private final Player player;
    private final ItemKind kind;

    ItemListMenu(Player player, ItemKind kind) {
        this.player = player;
        this.kind = kind;
    }

    void open() {
        MessagesConfig.Editor messages = ItemEditor.messages();
        InventoryGui gui = new InventoryGui(QAMain.getInstance(), player, messages.title, LAYOUT);
        gui.setCloseAction(close -> false);
        gui.addElement(new StaticGuiElement('#', Icon.of(XMaterial.BLACK_STAINED_GLASS_PANE).name("&r").build(), click -> true));

        GuiElementGroup tabs = new GuiElementGroup('t');
        for (ItemKind other : ItemKind.values())
            tabs.addElement(new StaticGuiElement('t', Icon.of(other.getIcon()).name(other.getDisplayName()).glow(other == kind).build(), click -> {
                if (other != kind) new ItemListMenu(player, other).open();
                return true;
            }));
        gui.addElement(tabs);

        GuiElementGroup items = new GuiElementGroup('i');
        List<CustomBaseObject> sorted = new ArrayList<>(kind.getItems());
        sorted.sort(Comparator.comparing(CustomBaseObject::getName, String.CASE_INSENSITIVE_ORDER));
        for (CustomBaseObject item : sorted) {
            ItemStack icon = QualityArmory.getCustomItemAsItemStack(item);
            if (icon == null) continue;
            items.addElement(new StaticGuiElement('i', Icon.of(icon).lore("", "&8" + item.getName(), messages.clickToEdit, messages.clickToCopy).build(), click -> {
                if (click.getType().isRightClick())
                    copy(item);
                else
                    ItemEditor.edit(player, kind, item.getName());
                return true;
            }));
        }
        gui.addElement(items);
        gui.addElement(new NavigationItem(QAMain.getInstance().getMenuManager(), false).createElement());
        gui.addElement(new NavigationItem(QAMain.getInstance().getMenuManager(), true).createElement());
        gui.addElement(ItemEditorMenu.rangeButton('r', player));

        InventoryGui.clearHistory(player);
        gui.show(player);
    }

    private void copy(CustomBaseObject source) {
        player.closeInventory();
        ChatInput.ask(player, MessagesConfig.format(ItemEditor.messages().askName, "item", source.getDisplayName()), text -> {
            if (text == null) {
                open();
                return;
            }
            String name = ChatColor.stripColor(text).toLowerCase(Locale.ROOT).replace(' ', '_');
            if (!ItemCreator.isNameFree(kind, name)) {
                ItemEditor.send(player, ItemEditor.messages().invalidName);
                copy(source);
                return;
            }
            try {
                if (ItemCreator.copy(kind, source, name))
                    ItemEditor.edit(player, kind, name);
                else
                    ItemEditor.send(player, ItemEditor.messages().notEditable);
            } catch (IOException e) {
                ErrorReporter.report("copying an item", e);
                ItemEditor.send(player, ItemEditor.messages().notSaved);
            }
        });
    }
}
