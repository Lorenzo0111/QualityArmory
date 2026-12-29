package me.zombie_striker.qg.ammo;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.CustomItemManager;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.guns.ballistics.Ballistics;
import me.zombie_striker.qg.handlers.MultiVersionLookup;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.function.UnaryOperator;

public class Ammo extends CustomBaseObject {

	boolean indiDrop;

	int returnAmount;


	private double piercingDamage = 1;
	private int armorPiercing = 0;
	private UnaryOperator<Ballistics> ballistics = UnaryOperator.identity();

	public static final String NO_SKIN_STRING = "Dont Use Skin";
	private String skullowner = null;
	private String base64SkinURL = NO_SKIN_STRING;

	public Ammo(String name, MaterialStorage ms, int maxAmount, boolean indiDrop, int returnamount,
			double cost, ItemStack[] ingredients, double piercing) {
		this(name, ChatColor.GOLD + name, null, ms, maxAmount, indiDrop, returnamount, cost, ingredients,
				piercing);
	}

	public Ammo(String name, List<String> lore, MaterialStorage ms, int maxAmount, boolean indiDrop,
			int returnamount, double cost, ItemStack[] ingredients, double piercing) {
		this(name, ChatColor.GOLD + name, lore, ms, maxAmount, indiDrop, returnamount, cost, ingredients,
				piercing);
	}

	public Ammo(String name, String displayName,MaterialStorage ms, int maxAmount, boolean indiDrop,
			int returnamount, double cost, ItemStack[] ingredients, double piercing) {
		this(name, displayName, null, ms, maxAmount, indiDrop, returnamount, cost, ingredients, piercing);
	}

	public Ammo(String name, String displayName, List<String> lore, MaterialStorage ms, int maxAmount,
			boolean indiDrop, int returnamount, double cost, ItemStack[] ingredients, double piercing) {
		super(name,ms,displayName,lore,false);
		setMaxItemStack(maxAmount);
		this.indiDrop = indiDrop;
		super.setIngredients(ingredients);
		this.returnAmount = returnamount;

		this.setPrice(cost);

		this.piercingDamage = piercing;

		AmmoType.addAmmo(this, name);
	}


	public boolean hasCustomSkin() {
		return ! NO_SKIN_STRING.equals(base64SkinURL);
	}
	public String getCustomSkin() {
		return base64SkinURL;
	}
	public void setCustomSkin(String skin) {
		this.base64SkinURL = skin;
	}
	
	public void setSkullOwner(String s) {
		skullowner = s;
	}
	
	public boolean isSkull() {
		return skullowner!=null;
	}
	public String getSkullOwner() {
		return skullowner;
	}

	/**
	 * @return The ballistics of a gun that uses this ammo.
	 */
	public Ballistics applyBallistics(Ballistics base) {
		return ballistics.apply(base);
	}

	/**
	 * @param ballistics changes the ballistics of the guns that use this ammo.
	 */
	public void setBallistics(UnaryOperator<Ballistics> ballistics) {
		this.ballistics = ballistics;
	}

	/**
	 * @return How many armor classes this ammo ignores.
	 */
	public int getArmorPiercing() {
		return armorPiercing;
	}

	public void setArmorPiercing(int armorPiercing) {
		this.armorPiercing = armorPiercing;
	}

	public double getPiercingDamage() {
		return piercingDamage;
	}

	public boolean individualDrop() {
		return indiDrop;
	}


	@Override
	public boolean is18Support() {
		return false;
	}

	@Override
	public void set18Supported(boolean b) {		
	}


	@Override
	public boolean onRMB(Player e, ItemStack usedItem) {
		QAMain.DEBUG("The item being click is ammo!");
		Block b = e.getTargetBlock(null,6);
		if (usedItem.getType() == Material.DIAMOND_HOE
				&& (b.getType() == Material.DIRT
						||b.getType() == XMaterial.GRASS_BLOCK.parseMaterial()
						|| b.getType() == MultiVersionLookup.getGrassPath()
						|| b.getType() == MultiVersionLookup.getMycil()))
			return true;
		return false;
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
		return CustomItemManager.getItemType("gun").getItem(this.getItemData().getMat(),this.getItemData().getData(),this.getItemData().getVariant());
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
