package me.zombie_striker.qg.config;

import me.zombie_striker.qg.armor.HitZone;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * The file of armor worn on a slot, with a class and plates. {@link ArmorYML} is for helmets that protect a range of heights.
 */
public class BodyArmorYML extends ArmoryYML {

	public BodyArmorYML(File file) {
		super(file);
	}

	/**
	 * The tags that every other item gets, such as the damage and the weapon sounds, mean nothing here.
	 */
	@Override
	public void verifyAllTagsExist() {
	}

	/**
	 * Sets what it protects. Without this it is what the slot covers.
	 */
	public BodyArmorYML setCovers(HitZone... zones) {
		List<String> names = new ArrayList<>();
		for (HitZone zone : zones)
			names.add(zone.name());
		set(false, "covers", names);
		return this;
	}

	/**
	 * @param speed the change in movement speed while worn: -0.1 is 10% slower
	 */
	public BodyArmorYML setSpeed(double speed) {
		set(false, "speed", speed);
		return this;
	}

	/**
	 * @param color a hex color for leather armor, such as "#4a4f57"
	 */
	public BodyArmorYML setColor(String color) {
		set(false, "color", color);
		return this;
	}

	/**
	 * @param model the equipment model of the resourcepack shown on players (1.21.2+)
	 */
	public BodyArmorYML setModel(String model) {
		set(false, "model", model);
		return this;
	}
}
