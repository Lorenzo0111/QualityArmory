package me.zombie_striker.qg.attachments;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.CustomItemManager;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.parts.GunPart;
import me.zombie_striker.qg.guns.parts.StatModifier;
import me.zombie_striker.qg.items.Rarity;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.List;

/**
 * An item mounted on a {@link AttachmentSlot slot} of a gun.
 * <p>
 * The stats it changes come from its file. Extend this class for anything else an attachment does, by overriding
 * {@link #customize} for changes to the gun and {@link #onHeld} for effects while the gun is held, and register
 * it in {@link AttachmentTypes}.
 */
public abstract class Attachment extends CustomBaseObject implements GunPart {
    private final AttachmentSlot slot;
    private final Collection<StatModifier> modifiers;
    private final AttachmentFilter filter;
    private final String model;
    private final Rarity rarity;

    protected Attachment(AttachmentSettings settings) {
        super(settings.getName(), settings.getStorage(), settings.getDisplayName(), settings.getLore(), false);
        this.slot = settings.getSlot();
        this.modifiers = settings.getModifiers();
        this.filter = settings.getFilter();
        this.model = settings.getModel();
        this.rarity = settings.getRarity();
        if (rarity != null)
            setDisplayname(rarity.getColor() + ChatColor.stripColor(getDisplayName()));
    }

    /**
     * @return The lore of the file, followed by what the attachment does.
     */
    @Override
    public List<String> getCustomLore() {
        List<String> lore = super.getCustomLore();
        if (rarity != null)
            lore.add(QAMain.getMessages().rarities.lore + rarity.getDisplayName());
        lore.add(QAMain.getMessages().attachments.slot + slot.getDisplayName());
        for (StatModifier modifier : modifiers)
            lore.add(" " + modifier.describe());
        addDetails(lore);
        lore.add(QAMain.getMessages().attachments.howToAttach);
        return lore;
    }

    /**
     * Adds lines about what the attachment does besides changing stats.
     */
    protected void addDetails(List<String> lore) {
    }

    /**
     * Changes what is not a {@link me.zombie_striker.qg.guns.parts.Stat} of a gun with this attachment.
     */
    protected void customize(Gun gun) {
    }

    @Override
    public final void apply(Gun gun) {
        gun.setModelPart(slot.getIndex(), model);
        customize(gun);
    }

    @Override
    public final Collection<StatModifier> getModifiers() {
        return modifiers;
    }

    @Override
    public void describe(Gun gun, List<String> lore) {
        lore.add(ChatColor.DARK_GRAY + "\u25b8 " + ChatColor.GRAY + slot.getDisplayName() + ": " + getDisplayName());
    }

    /**
     * @return How special the attachment is, or null if it has no rarity.
     */
    public final Rarity getRarity() {
        return rarity;
    }

    public final AttachmentSlot getSlot() {
        return slot;
    }

    /**
     * @return Whether the attachment can be mounted on a gun.
     */
    public final boolean fits(Gun gun) {
        return gun.getAttachmentSlots().contains(slot) && filter.test(gun);
    }

    @Override
    public ItemStack getItemStack() {
        return CustomItemManager.getItemType("gun").getItem(getItemData());
    }

    @Override
    public boolean is18Support() {
        return false;
    }

    @Override
    public void set18Supported(boolean supported) {
    }

    @Override
    public boolean onRMB(Player player, ItemStack usedItem) {
        player.sendMessage(QAMain.getMessages().general.prefix + " " + QAMain.getMessages().attachments.howToAttach);
        return true;
    }

    @Override
    public boolean onLMB(Player player, ItemStack usedItem) {
        return false;
    }

    @Override
    public boolean onShift(Player player, ItemStack usedItem, boolean toggle) {
        return false;
    }

    @Override
    public boolean onSwapTo(Player player, ItemStack usedItem) {
        return false;
    }

    @Override
    public boolean onSwapAway(Player player, ItemStack usedItem) {
        return false;
    }
}
