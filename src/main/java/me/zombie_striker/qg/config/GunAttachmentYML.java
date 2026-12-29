package me.zombie_striker.qg.config;

import me.zombie_striker.qg.guns.parts.Stat;
import me.zombie_striker.qg.guns.utils.WeaponType;
import me.zombie_striker.qg.items.Rarity;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The file of an attachment that is mounted on a slot of a gun. {@link AttachmentYML} is for the ones that replace it.
 */
public class GunAttachmentYML extends ArmoryYML {

	public GunAttachmentYML(File file) {
		super(file);
	}

	/**
	 * The tags that every other item gets, such as the damage and the weapon sounds, mean nothing here.
	 */
	@Override
	public void verifyAllTagsExist() {
	}

	/**
	 * @param change written as "+10", "-20%", "x1.5" or "=4"
	 */
	public GunAttachmentYML setModifier(Stat stat, String change) {
		set(false, "modifiers." + stat.getKey(), change);
		return this;
	}

	/**
	 * Sets a value that only some attachment types have.
	 */
	public GunAttachmentYML setOption(String name, Object value) {
		set(false, "options." + name, value);
		return this;
	}

	public GunAttachmentYML setRarity(Rarity rarity) {
		set(false, "rarity", rarity.name().toLowerCase(Locale.ROOT));
		return this;
	}

	/**
	 * Sets the model the resourcepack shows on the gun. Without this it is the name.
	 */
	public GunAttachmentYML setModel(String model) {
		set(false, "model", model);
		return this;
	}

	/**
	 * Limits the guns it can be mounted on. Without this it fits every gun that has the slot.
	 */
	public GunAttachmentYML setWeaponTypes(WeaponType... types) {
		List<String> names = new ArrayList<>();
		for (WeaponType type : types)
			names.add(type.name());
		set(false, "fits.weapon-types", names);
		return this;
	}
}
