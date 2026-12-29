package me.zombie_striker.qg.config;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.bukkit.Material;

import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.ammo.Ammo;
import me.zombie_striker.qg.armor.ArmorSlot;
import me.zombie_striker.qg.attachments.AttachmentSlot;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.utils.WeaponSounds;
import me.zombie_striker.qg.guns.utils.WeaponType;
import me.zombie_striker.qg.items.Rarity;

public class GunYMLCreator {

	public static GunYML createNewDefaultGun(File dataFolder, String name, String displayname, int id,
			List<String> craftingRequirements, WeaponType weapontype, WeaponSounds ws, boolean enableIronSights,
			String ammotype, int damage, int maxBullets, int cost) {
		return createNewCustomGun(dataFolder, "default_" + name, name, displayname, id, craftingRequirements,
				weapontype, ws, enableIronSights, ammotype, damage, maxBullets, cost);
	}

	public static GunYML createNewCustomGun(File dataFolder, String filename, String name, String displayname, int id,
			List<String> craftingRequirements, WeaponType weapontype, WeaponSounds ws, boolean enableIronSights,
			String ammotype, int damage, int maxBullets, int cost) {

		File f2 = new File(dataFolder, "newGuns/" + filename + ".yml");
		if (!new File(dataFolder, "newGuns").exists())
			new File(dataFolder, "newGuns").mkdirs();

		GunYML h = new GunYML(f2);

		
		h.set(false, "name", name);
		h.set(false, "display-name", displayname.startsWith("&") ? displayname : "&6" + displayname);

		h.set(false, "id", id);
		h.set(false, "variant", 0);
		h.set(false, "crafting-requirements", craftingRequirements);
		h.set(false, "weapon-type", weapontype.name());
		h.set(false, "weapon-sounds", ws != null ? ws.getSoundName() : WeaponSounds.getSoundByType(weapontype));
		StringBuilder validGuns = new StringBuilder();
		for (WeaponType g : WeaponType.values()) {
			validGuns.append(g.name() + ", ");
		}
		//h.set(false, "_VALID_WEAPON_TYPES", validGuns.toString());
		h.set(false, "enable-iron-sights", enableIronSights);
		h.set(false, "ammo-type", ammotype);
		h.set(false, "damage", damage);
		h.set(false, "max-bullets", maxBullets);

		h.set(false, "price", cost);

		return h;
	}

	public static ArmoryYML createAmmo(boolean forceUpdate, File dataFolder, boolean invalid, String name,
			String displayname,  Material type, int id, List<String> craftingRequirements, int cost, double severity, int maxAmount) {
		return createAmmo(forceUpdate, dataFolder, invalid, "default_" + name, name, displayname, null,
				type, id, craftingRequirements, cost, severity, maxAmount);
	}

	public static ArmoryYML createAmmo(boolean forceUpdate, File dataFolder, boolean invalid, String name,
			String displayname,  Material type, int id, List<String> craftingRequirements, int cost, double severity, int maxAmount,
			int returnamount) {
		return createAmmo(forceUpdate, dataFolder, invalid, "default_" + name, name, displayname, null,
			type, id, craftingRequirements, cost, severity, maxAmount, returnamount);
	}
	public static ArmoryYML createAmmo(boolean forceUpdate, File dataFolder, boolean invalid, String filename,
			String name, String displayname, List<String> lore, Material type, int id,
			List<String> craftingRequirements, int cost, double severity, int maxAmount) {
		return createAmmo(forceUpdate, dataFolder, invalid, filename, name, displayname, lore, type, id,
				craftingRequirements, cost, severity, maxAmount, maxAmount);
	}

	public static ArmoryYML createAmmo(boolean forceUpdate, File dataFolder, boolean invalid, String filename,
			String name, String displayname, List<String> lore, Material type, int id,
			List<String> craftingRequirements, int cost, double severity, int maxAmount, int returnamount) {
		return createSkullAmmo(forceUpdate, dataFolder, invalid, filename, name, displayname, lore, type, id, null,
				craftingRequirements, cost, severity, maxAmount, returnamount);
	}

	public static ArmoryYML createSkullAmmo(boolean forceUpdate, File dataFolder, boolean invalid, String filename,
			String name, String displayname, List<String> lore, Material type, int id, String SKULL_OWNER,
			List<String> craftingRequirements, int cost, double severity, int maxAmount) {
		return createSkullAmmo(forceUpdate, dataFolder, invalid, filename, name, displayname, lore, type, id,
				SKULL_OWNER, craftingRequirements, cost, severity, maxAmount, maxAmount);
	}

	public static ArmoryYML createSkullAmmo(boolean forceUpdate, File dataFolder, boolean invalid, String filename,
			String name, String displayname, List<String> lore, Material type, int id, String SKULL_OWNER,
			List<String> craftingRequirements, int cost, double severity, int maxAmount, int craftingReturn) {
		File f2 = new File(dataFolder, "ammo/" + filename + ".yml");
		if (!new File(dataFolder, "ammo").exists())
			new File(dataFolder, "ammo").mkdirs();

		ArmoryYML h = new ArmoryYML(f2);

		h.set(invalid, "invalid", invalid);
		h.set(invalid, "name", name);
		h.set(invalid, "display-name", displayname);
		h.set(invalid, "lore", (lore == null ? new ArrayList<String>() : lore));
		h.set(invalid, "id", id);
		h.set(invalid, "crafting-requirements", craftingRequirements);
		h.set(invalid, "crafting-return-amount", craftingReturn);
		h.set(invalid, "price", cost);
		h.set(invalid, "max-item-stack", maxAmount);
		h.set(invalid, "material", type.name());

		if (SKULL_OWNER != null) {
			h.set(invalid, "skull-owner", SKULL_OWNER);
			h.set(invalid, "skull-owner-custom-url", Ammo.NO_SKIN_STRING);
		}

		h.set(invalid, "piercing-severity", severity);
		if (h.saveNow)
			h.save();
		return h;
	}

	public static AttachmentYML createAttachment(boolean forceUpdate, File dataFolder, boolean invalid, String filename,
			String name, String displayname, List<String> lore, MaterialStorage ms, List<String> craftingRequirements,
			int cost, Gun originalGun) {
		return createAttachment(forceUpdate, dataFolder, invalid, filename, name, displayname, lore, ms,
				craftingRequirements, cost, originalGun.getName());
	}

	public static AttachmentYML createAttachment(boolean forceUpdate, File dataFolder, boolean invalid, String filename,
			String name, String displayname, List<String> lore, MaterialStorage ms, List<String> craftingRequirements,
			int cost, String originalGun) {
		File f2 = new File(dataFolder, "attachments/" + filename + ".yml");
		if (!new File(dataFolder, "attachments").exists())
			new File(dataFolder, "attachments").mkdirs();
		AttachmentYML h = new AttachmentYML(f2);
		if (invalid)
			h.set(false, "how-to-use",
					"Below is just the required values to create a new attachment for the 'basegun'. If you want to modify more parts of the gun, copy the value you want to change from the 'base' gun and paste it here with the value you want.");

		h.set(invalid, "invalid", invalid);
		h.set(invalid, "name", name);
		h.set(invalid, "display-name", displayname.startsWith("&")?displayname:"&6"+displayname);
		h.set(invalid, "lore", (lore == null ? new ArrayList<String>() : lore));
		h.set(invalid, "id", ms.getData());
		h.set(invalid, "crafting-requirements", craftingRequirements);
		h.set(invalid, "price", cost);
		h.set(invalid, "material", ms.getMat().name());

		h.set(invalid, "base-gun", originalGun);
		if (!invalid) {

		}
		if (h.saveNow)
			h.save();
		return h;

	}

	/**
	 * Creates a default attachment that is mounted on a slot of a gun, instead of replacing the gun.
	 *
	 * @param type one of the types of {@link me.zombie_striker.qg.attachments.AttachmentTypes}
	 */
	public static GunAttachmentYML createDefaultGunAttachment(File dataFolder, String name, String displayname, String lore,
			MaterialStorage ms, AttachmentSlot slot, String type, int cost, List<String> craftingRequirements) {
		return createGunAttachment(dataFolder, "default_" + name, name, displayname, lore, ms, slot, type, cost, craftingRequirements);
	}

	/**
	 * Creates a default skin. The resourcepack shows {@code gun/skins/<name>/<gun>} (1.21.4+).
	 */
	public static GunAttachmentYML createDefaultSkin(File dataFolder, String name, String displayname, String lore,
			MaterialStorage ms, Rarity rarity, int cost, List<String> craftingRequirements) {
		return createGunAttachment(dataFolder, "default_skin_" + name, name + "skin", displayname, lore, ms,
				AttachmentSlot.SKIN, "skin", cost, craftingRequirements).setModel(name).setRarity(rarity);
	}

	private static GunAttachmentYML createGunAttachment(File dataFolder, String filename, String name, String displayname,
			String lore, MaterialStorage ms, AttachmentSlot slot, String type, int cost, List<String> craftingRequirements) {
		GunAttachmentYML h = new GunAttachmentYML(new File(dataFolder, "attachments/" + filename + ".yml"));

		h.set(false, "name", name);
		h.set(false, "display-name", displayname);
		h.set(false, "lore", Collections.singletonList(lore));
		h.set(false, "material", ms.getMat().name());
		h.set(false, "id", ms.getData());
		h.set(false, "slot", slot.getName());
		h.set(false, "type", type);
		h.set(false, "price", cost);
		h.set(false, "allow-in-shop", true);
		h.set(false, "crafting-requirements", craftingRequirements);
		return h;
	}

	public static ArmorYML createDefaultArmor(File dataFolder, boolean invalid, String name, String displayname,
			List<String> lore, int id, List<String> craftingRequirements, int cost, WeaponType misctype, double min,
			double max, boolean stopHeadshots) {
		return createArmor(false, dataFolder, invalid, "default_" + name, name, "&6" + displayname, lore, id,
				craftingRequirements, cost, misctype, min, max, stopHeadshots);
	}

	public static ArmorYML createArmor(boolean forceUpdate, File dataFolder, boolean invalid, String filename,
			String name, String displayname, List<String> lore, int id, List<String> craftingRequirements, int cost,
			WeaponType misctype, double min, double max, boolean stopHeadshots) {
		File f2 = new File(dataFolder, "armor/" + filename + ".yml");
		if (!new File(dataFolder, "armor").exists())
			new File(dataFolder, "armor").mkdirs();
		ArmorYML h = new ArmorYML(f2);

		h.set(invalid, "invalid", invalid);
		h.set(invalid, "name", name);
		h.set(invalid, "display-name", displayname);
		h.set(invalid, "lore", (lore == null ? new ArrayList<String>() : lore));
		h.set(invalid, "id", id);
		h.set(invalid, "crafting-requirements", craftingRequirements);
		h.set(invalid, "price", cost);
		// h.setNoSave(false, "material", type.name());

		h.set(invalid, "misc-type", misctype.name());

		h.set("min-protection-height", min);
		h.set("max-protection-height", max);
		h.set("stops-headshots", stopHeadshots);
		if (h.saveNow)
			h.save();
		return h;
	}

	/**
	 * Creates default armor that is worn on a slot and stops bullets with its class and plates.
	 *
	 * @param armorClass from 1 to 6
	 * @param plates     damage the plates absorb before they break, or 0 to never break
	 * @param protection vanilla armor points, against anything that isn't a bullet
	 */
	public static BodyArmorYML createDefaultBodyArmor(File dataFolder, String name, String displayname, String lore,
			Material type, int id, ArmorSlot slot, int armorClass, int plates, int protection, int cost,
			List<String> craftingRequirements) {
		BodyArmorYML h = new BodyArmorYML(new File(dataFolder, "armor/default_" + name + ".yml"));

		h.set(false, "name", name);
		h.set(false, "display-name", "&6" + displayname);
		h.set(false, "lore", Collections.singletonList(lore));
		h.set(false, "material", type.name());
		h.set(false, "id", id);
		h.set(false, "slot", slot.name().toLowerCase(Locale.ROOT));
		h.set(false, "armor-class", armorClass);
		h.set(false, "plates", plates);
		h.set(false, "protection", protection);
		h.set(false, "price", cost);
		h.set(false, "allow-in-shop", true);
		h.set(false, "crafting-requirements", craftingRequirements);
		return h;
	}

	/**
	 * Creates a default misc item of a type that isn't a {@link WeaponType}.
	 *
	 * @param misctype one of the types of {@link me.zombie_striker.qg.miscitems.MiscItemManager}
	 */
	public static MiscYML createDefaultMisc(File dataFolder, String name, String displayname, List<String> lore,
			MaterialStorage ms, String misctype, int cost, List<String> craftingRequirements) {
		MiscYML h = new MiscYML(new File(dataFolder, "misc/default_" + name + ".yml"));

		h.set(false, "name", name);
		h.set(false, "display-name", displayname);
		h.set(false, "lore", lore);
		h.set(false, "material", ms.getMat().name());
		h.set(false, "id", ms.getData());
		h.set(false, "misc-type", misctype);
		h.set(false, "price", cost);
		h.set(false, "allow-in-shop", true);
		h.set(false, "crafting-requirements", craftingRequirements);
		return h;
	}

	public static MiscYML createMisc(boolean forceUpdate, File dataFolder, boolean invalid, String filename,
			String name, String displayname, List<String> lore, MaterialStorage ms, List<String> craftingRequirements,
			int cost, WeaponType misctype, int damage, int durability) {
		return createMisc(forceUpdate, dataFolder, invalid, filename, name, displayname, lore, ms.getMat(),
				ms.getData(), craftingRequirements, cost, misctype, damage, durability);
	}

	public static MiscYML createMisc(boolean forceUpdate, File dataFolder, boolean invalid, String filename,
			String name, String displayname, List<String> lore, Material type, int id,
			List<String> craftingRequirements, int cost, WeaponType misctype, int damage, int durability) {
		File f2 = new File(dataFolder, "misc/" + filename + ".yml");
		if (!new File(dataFolder, "misc").exists())
			new File(dataFolder, "misc").mkdirs();
		MiscYML h = new MiscYML(f2);
		h.set(invalid, "invalid", invalid);
		h.set(invalid, "name", name);
		h.set(invalid, "display-name", displayname);
		h.set(invalid, "lore", (lore == null ? new ArrayList<String>() : lore));
		h.set(invalid, "id", id);
		h.set(invalid, "crafting-requirements", craftingRequirements);
		h.set(invalid, "price", cost);
		h.set(invalid, "material", type.name());

		h.set(invalid, "damage", damage);
		h.set(invalid, "durability", durability);

		h.setMiscType(misctype);
		if (h.saveNow)
			h.save();
		return h;
	}
}
