package me.zombie_striker.qg.armor;

import com.cryptomorin.xseries.XAttribute;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.CustomItemManager;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.Equippable;
import org.bukkit.Color;
import org.bukkit.Sound;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ArmorObject extends CustomBaseObject {

	/** Hides the color in the lore (1.16.2+). */
	private static final ItemFlag HIDE_DYE = Compat.hasField("org.bukkit.inventory.ItemFlag", "HIDE_DYE") ? ItemFlag.valueOf("HIDE_DYE") : null;

	private int protection = 0;
	private double heightMin = 1;
	private double heightMax = 1.5;
	private double shiftingHeightOffset = -0.1;

	private boolean negateHeadshots = false;

	private ArmorSlot slot = ArmorSlot.HEAD;
	private Set<HitZone> zones = slot.getZones();
	private int armorClass = 0;
	private int plates = 0;
	private double speed = 0;
	private Color color;
	private String model;

	public ArmorObject(String name, String displayname, List<String> lore, ItemStack[] ing, MaterialStorage st,
			double cost) {
		super(name,st,displayname,lore,false);
		super.setIngredients(ing);
		this.setPrice(cost);
	}

	public void setNegateHeadshots(boolean b) {
		this.negateHeadshots = b;
	}

	public boolean getNegateHeadshots() {
		return negateHeadshots;
	}

	public double getMinH() {
		return heightMin;
	}

	public double getMaxH() {
		return heightMax;
	}

	public void setHeightMax(double heightMax) {
		this.heightMax = heightMax;
	}

	public void setHeightMin(double heightMin) {
		this.heightMin = heightMin;
	}

	public int getProtection() {
		return protection;
	}

	public void setProtection(int protection) {
		this.protection = protection;
	}

	public double getShifitngHeightOffset() {
		return shiftingHeightOffset;
	}

	/**
	 * @return Where the armor is worn.
	 */
	public ArmorSlot getSlot() {
		return slot;
	}

	/**
	 * Sets where the armor is worn, and what it covers to what that slot usually does.
	 */
	public void setSlot(ArmorSlot slot) {
		this.slot = slot;
		this.zones = slot.getZones();
	}

	public boolean covers(HitZone zone) {
		return zones.contains(zone);
	}

	public void setZones(Set<HitZone> zones) {
		this.zones = zones;
	}

	/**
	 * @return How strong the armor is. 0 for helmets that protect a range of heights instead.
	 */
	public int getArmorClass() {
		return armorClass;
	}

	public void setArmorClass(int armorClass) {
		this.armorClass = armorClass;
	}

	/**
	 * @return How much damage new plates absorb before they break, or 0 if the armor never breaks.
	 */
	public int getPlates() {
		return plates;
	}

	public void setPlates(int plates) {
		this.plates = plates;
	}

	/**
	 * @param speed the change in movement speed while worn: -0.1 is 10% slower.
	 */
	public void setSpeed(double speed) {
		this.speed = speed;
	}

	/**
	 * @param color the color of leather armor, or null to leave it as it is.
	 */
	public void setColor(Color color) {
		this.color = color;
	}

	/**
	 * @param model how the resourcepack shows the armor on players (1.21.2+), or null to show the item.
	 */
	public void setModel(String model) {
		this.model = model;
	}

	@Override
	public boolean is18Support() {
		return false;
	}

	@Override
	public void set18Supported(boolean b) {
	}

	@SuppressWarnings("deprecation")
	@Override
	public boolean onRMB(Player e, ItemStack usedItem) {
			QAMain.DEBUG("A Player is about to put on armor!");
			ItemStack worn = slot.get(e);
			e.setItemInHand(worn);
			slot.set(e, usedItem);
			if (Compat.MODERN_SOUNDS)
				e.getPlayer().playSound(e.getLocation(), Sound.ITEM_ARMOR_EQUIP_IRON, 2, 1);
			return true;
		
	}

	@Override
	public boolean onShift(Player shooter, ItemStack usedItem, boolean toggle) {
		return false;
	}

	@Override
	public boolean onLMB(Player e, ItemStack usedItem) {
		return false;
	}

	@Override
	public ItemStack getItemStack() {
		return CustomItemManager.getItemType("gun").getItem(getItemData());
	}

	/**
	 * Makes an item of this armor wearable, with its attributes and look.
	 */
	public void applyTo(ItemMeta meta) {
		if (Compat.ITEM_ATTRIBUTES) {
			String slotName = slot.name().toLowerCase(Locale.ROOT);
			// Also set when it is 0, to replace the armor points of the material
			if (protection != 0 || armorClass > 0)
				meta.addAttributeModifier(XAttribute.ARMOR.get(), XAttribute.createModifier("qualityarmory:armor_" + slotName,
						protection, AttributeModifier.Operation.ADD_NUMBER, slot.getEquipmentSlot()));
			if (speed != 0)
				meta.addAttributeModifier(XAttribute.MOVEMENT_SPEED.get(), XAttribute.createModifier("qualityarmory:speed_" + slotName,
						speed, AttributeModifier.Operation.ADD_SCALAR, slot.getEquipmentSlot()));
		}
		if (color != null && meta instanceof LeatherArmorMeta) {
			((LeatherArmorMeta) meta).setColor(color);
			if (HIDE_DYE != null) meta.addItemFlags(HIDE_DYE);
		}
		Equippable.set(meta, slot.getEquipmentSlot(), model);
	}

	@Override
	public boolean onSwapTo(Player shooter, ItemStack usedItem) {
		return false;
	}

	@Override
	public boolean onSwapAway(Player shooter, ItemStack usedItem) {
		return false;
	}

}
