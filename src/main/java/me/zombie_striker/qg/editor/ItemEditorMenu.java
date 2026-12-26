package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;
import de.themoep.inventorygui.GuiElementGroup;
import de.themoep.inventorygui.InventoryGui;
import de.themoep.inventorygui.StaticGuiElement;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.gui.items.Icon;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/**
 * Changes the settings of one item, with a preview that is updated after every click.
 */
final class ItemEditorMenu {
    private static final String[] LAYOUT = {
            "#tttt#P##",
            "#########",
            "fffffffff",
            "fffffffff",
            "#########",
            "B##g#r#uS"
    };

    private final Player player;
    private final ItemDraft draft;
    private final InventoryGui gui;
    private EditorTab tab;

    ItemEditorMenu(Player player, ItemDraft draft) {
        this(player, draft, draft.getKind().getTabs().get(0));
    }

    private ItemEditorMenu(Player player, ItemDraft draft, EditorTab tab) {
        this.player = player;
        this.draft = draft;
        this.tab = tab;
        this.gui = new InventoryGui(QAMain.getInstance(), player, messages().title + " " + ChatColor.DARK_GRAY + "\u00bb "
                + ChatColor.stripColor(draft.getPreview().getDisplayName()), LAYOUT);
        this.gui.setCloseAction(close -> false);
    }

    void open() {
        fill();
        InventoryGui.clearHistory(player);
        gui.show(player);
    }

    private void refresh() {
        ItemEditor.updateTestGuns(player, draft, draft);
        fill();
        gui.draw(player, false);
    }

    private void fill() {
        gui.addElement(new StaticGuiElement('#', Icon.of(XMaterial.BLACK_STAINED_GLASS_PANE).name("&r").build(), click -> true));
        gui.addElement(new StaticGuiElement('P', draft.createIcon(), click -> true));

        GuiElementGroup tabs = new GuiElementGroup('t');
        for (EditorTab other : draft.getKind().getTabs())
            tabs.addElement(new StaticGuiElement('t', Icon.of(other.getIcon()).name("&e" + other.getName()).glow(other == tab).build(), click -> {
                tab = other;
                refresh();
                return true;
            }));
        tabs.setFiller(Icon.of(XMaterial.BLACK_STAINED_GLASS_PANE).name("&r").build());
        gui.addElement(tabs);

        GuiElementGroup fields = new GuiElementGroup('f');
        for (EditorField field : tab.getFields())
            fields.addElement(new StaticGuiElement('f', icon(field), click -> {
                click(field, click.getType());
                return true;
            }));
        gui.addElement(fields);

        gui.addElement(button('B', Icon.of(XMaterial.BARRIER).name(messages().back).lore(messages().backLore), () -> {
            ItemEditor.discard(player);
            new ItemListMenu(player, draft.getKind()).open();
        }));
        if (draft.getKind() == ItemKind.GUN)
            gui.addElement(button('g', Icon.of(XMaterial.CROSSBOW).name(messages().testGun).lore(messages().testGunDescription),
                    () -> ItemEditor.giveTestGun(player, draft)));
        else
            gui.addElement(new StaticGuiElement('g', Icon.of(XMaterial.BLACK_STAINED_GLASS_PANE).name("&r").build(), click -> true));
        gui.addElement(rangeButton('r', player));
        gui.addElement(button('u', Icon.of(draft.canUndo() ? XMaterial.SPECTRAL_ARROW : XMaterial.ARROW).name(messages().undo), () -> {
            draft.undo();
            refresh();
        }));
        gui.addElement(button('S', Icon.of(draft.isChanged() ? XMaterial.LIME_DYE : XMaterial.GRAY_DYE)
                .name(messages().save).lore(messages().saveLore), () -> {
            if (!draft.isChanged()) return;
            ItemEditor.save(player, draft);
            refresh();
        }));
    }

    private ItemStack icon(EditorField field) {
        String value = field.describe(draft);
        Icon icon = Icon.of(field.getIcon()).name("&e" + field.getLabel())
                .lore("&f" + (value == null ? messages().defaultValue : value));
        if (draft.isChanged(field.getPath())) {
            Object saved = draft.getSaved(field.getPath());
            icon.glow(true).lore(messages().before + (saved == null ? messages().defaultValue : field.format(saved)));
        }
        return icon.lore("").lore(field.getHints()).lore(messages().hintReset).build();
    }

    private void click(EditorField field, ClickType click) {
        if (click == ClickType.CONTROL_DROP)
            apply(field, null);
        else
            field.click(draft, click, () -> ask(field));
        refreshIfOpen();
    }

    private void ask(EditorField field) {
        player.closeInventory();
        ChatInput.ask(player, MessagesConfig.format(messages().askValue, "setting", field.getLabel()), text -> {
            Object value = text == null ? null : field.parse(text);
            if (text != null && value == null)
                ItemEditor.send(player, messages().invalidValue);
            else if (text != null)
                apply(field, value);
            // The title may have changed
            ItemEditor.updateTestGuns(player, draft, draft);
            new ItemEditorMenu(player, draft, tab).open();
        });
    }

    private void apply(EditorField field, Object value) {
        if (!draft.set(field.getPath(), value))
            ItemEditor.send(player, messages().invalidValue);
    }

    private void refreshIfOpen() {
        if (gui.equals(InventoryGui.getOpen(player))) refresh();
    }

    static StaticGuiElement rangeButton(char key, Player player) {
        return button(key, Icon.of(XMaterial.TARGET).name(messages().range).lore(messages().rangeLore), () -> {
            player.closeInventory();
            TestRange.toggle(player);
        });
    }

    private static StaticGuiElement button(char key, Icon icon, Runnable action) {
        return new StaticGuiElement(key, icon.build(), click -> {
            action.run();
            return true;
        });
    }

    private static MessagesConfig.Editor messages() {
        return ItemEditor.messages();
    }
}
