package me.zombie_striker.qg.editor;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.parts.GunItems;
import me.zombie_striker.qg.guns.parts.GunLoadout;
import me.zombie_striker.qg.guns.parts.GunPart;
import me.zombie_striker.qg.utils.ErrorReporter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The drafts of the players that are editing items, and the guns to test them.
 * <p>
 * Test guns are normal items with the draft in their {@link GunLoadout}, so only they shoot with the new values.
 */
public final class ItemEditor implements Listener {
    public static final String PERMISSION = "qualityarmory.editor";
    /** The key in the {@link GunLoadout}, with the draft and its revision as the value. */
    private static final String KEY = "draft";
    private static final Map<UUID, ItemDraft> DRAFTS = new ConcurrentHashMap<>();

    public static void registerResolver() {
        GunLoadout.registerResolver(KEY, (gun, value) -> {
            for (ItemDraft draft : DRAFTS.values())
                if (isTesting(value, draft) && draft.getPreview() instanceof Gun)
                    return new DraftPart((Gun) draft.getPreview());
            return null;
        });
    }

    /**
     * Opens what the player was editing, or the list of items.
     */
    public static void open(Player player) {
        ChatInput.cancel(player);
        ItemDraft draft = DRAFTS.get(player.getUniqueId());
        if (draft != null)
            new ItemEditorMenu(player, draft).open();
        else
            new ItemListMenu(player, ItemKind.GUN).open();
    }

    static void edit(Player player, ItemKind kind, String name) {
        ItemDraft draft = ItemDraft.open(kind, name);
        if (draft == null) {
            send(player, messages().notEditable);
            return;
        }
        discard(player);
        DRAFTS.put(player.getUniqueId(), draft);
        new ItemEditorMenu(player, draft).open();
    }

    static void save(Player player, ItemDraft draft) {
        try {
            draft.save();
        } catch (IOException e) {
            ErrorReporter.report("saving an item of the editor", e);
            send(player, messages().notSaved);
            return;
        }
        updateTestGuns(player, draft, draft);
        send(player, MessagesConfig.format(messages().saved, "item", draft.getPreview().getDisplayName()));
    }

    /**
     * Forgets the changes that weren't saved.
     */
    static void discard(Player player) {
        ChatInput.cancel(player);
        ItemDraft draft = DRAFTS.remove(player.getUniqueId());
        if (draft == null) return;
        // Test guns can also be on the ground, in chests or in other inventories
        for (Gun gun : QAMain.getItemRegistry().getGuns().values())
            gun.forgetAssembled(loadout -> isOf(loadout, draft));
        updateTestGuns(player, draft, null);
        draft.close();
    }

    /**
     * Gives the player a full gun that always has the values of the draft.
     */
    static void giveTestGun(Player player, ItemDraft draft) {
        CustomBaseObject registered = QualityArmory.getCustomItemByName(draft.getName());
        if (!(registered instanceof Gun)) return;
        ItemStack item = QualityArmory.getCustomItemAsItemStack(registered);
        Gun gun = GunItems.setLoadout(item, ((Gun) registered).getLoadout().with(KEY, value(draft)));
        Gun.updateAmmo(gun, item, gun.getMaxBullets());
        QualityArmory.giveOrDrop(player, item);
        send(player, messages().testGunGiven);
    }

    /**
     * Shows the current values in the test guns of a player.
     *
     * @param current the draft they use now, or null to make them normal guns.
     */
    static void updateTestGuns(Player player, ItemDraft draft, ItemDraft current) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (contents[i] == null || !QualityArmory.isGun(contents[i])) continue;
            GunLoadout loadout = GunLoadout.read(contents[i]);
            if (!isOf(loadout, draft)) continue;
            ItemStack updated = contents[i].clone();
            GunItems.setLoadout(updated, loadout.with(KEY, current == null ? null : value(current)));
            player.getInventory().setItem(i, updated);
        }
    }

    private static String value(ItemDraft draft) {
        return draft.getId() + "." + draft.getRevision();
    }

    /**
     * @return Whether it is the loadout of a test gun of the draft, with any of its revisions.
     */
    private static boolean isOf(GunLoadout loadout, ItemDraft draft) {
        String value = loadout.get(KEY);
        return value != null && value.startsWith(draft.getId() + ".");
    }

    private static boolean isTesting(String value, ItemDraft draft) {
        return value.equals(value(draft));
    }

    static MessagesConfig.Editor messages() {
        return QAMain.getMessages().editor;
    }

    static void send(Player player, String message) {
        player.sendMessage(QAMain.getMessages().general.prefix + " " + message);
    }

    /**
     * Forgets every draft, when the plugin stops.
     */
    public static void closeAll() {
        for (ItemDraft draft : DRAFTS.values())
            draft.close();
        DRAFTS.clear();
        TestRange.removeAll();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        TestRange.remove(e.getPlayer());
        discard(e.getPlayer());
    }

    /** Replaces the gun type with the one of the draft. */
    private static final class DraftPart implements GunPart {
        private final Gun gun;

        private DraftPart(Gun gun) {
            this.gun = gun;
        }

        @Override
        public Gun replaceType(Gun type) {
            return gun;
        }

        @Override
        public void apply(Gun gun) {
            gun.setUnlimitedAmmo(true);
        }

        @Override
        public void describe(Gun gun, List<String> lore) {
            lore.add(messages().testGunLore);
        }
    }
}
