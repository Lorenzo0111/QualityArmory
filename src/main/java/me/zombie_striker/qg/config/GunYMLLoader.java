package me.zombie_striker.qg.config;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.ammo.Ammo;
import me.zombie_striker.qg.ammo.AmmoType;
import me.zombie_striker.qg.armor.*;
import me.zombie_striker.qg.attachments.*;
import me.zombie_striker.qg.config.items.*;
import me.zombie_striker.qg.config.items.GunAttachmentDefinition;
import me.zombie_striker.qg.crafting.Crafting;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.ballistics.Ballistics;
import me.zombie_striker.qg.guns.chargers.ChargingManager;
import me.zombie_striker.qg.guns.handling.*;
import me.zombie_striker.qg.guns.reloaders.ReloadingManager;
import me.zombie_striker.qg.guns.utils.WeaponSounds;
import me.zombie_striker.qg.guns.utils.WeaponType;
import me.zombie_striker.qg.miscitems.*;
import me.zombie_striker.qg.utils.LocalUtils;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;

/**
 * Loads the item files (guns, ammo, misc, armor and attachments) into the {@link me.zombie_striker.qg.state.ItemRegistry}.
 */
public class GunYMLLoader {
	/** Written to every gun file before v3, so it doesn't mean that the gun has its own death message. */
	private static final String GENERATED_DEATH_MESSAGE = "%player% was shot by %killer% using a %name%";
	private static final String GUNS = "newGuns";
	private static final String AMMO = "ammo";
	private static final String MISC = "misc";
	private static final String ARMOR = "armor";
	private static final String ATTACHMENTS = "attachments";

	/**
	 * Migrates every item file to the current key names. Runs before the default items are created,
	 * so their "only if unchanged" updates see the admin's values under the new names.
	 */
	public static void migrateAll(File dataFolder) {
		migrateFolder(new File(dataFolder, GUNS), GunDefinition::new, true);
		migrateFolder(new File(dataFolder, AMMO), AmmoDefinition::new, false);
		migrateFolder(new File(dataFolder, MISC), MiscDefinition::new, false);
		migrateFolder(new File(dataFolder, ARMOR), ArmorDefinition::new, false);
		migrateFolder(new File(dataFolder, ATTACHMENTS), AttachmentDefinition::new, false);
	}

	private static void migrateFolder(File folder, Function<File, ItemDefinition> factory, boolean mayContainCrackshot) {
		for (File file : itemFiles(folder)) {
			try {
				if (mayContainCrackshot && CrackshotLoader.isCrackshotGun(YamlConfiguration.loadConfiguration(file)))
					continue;
				factory.apply(file).load();
			} catch (RuntimeException e) {
				QAMain.getInstance().getLogger().log(Level.SEVERE, "Could not migrate item file " + file.getPath(), e);
			}
		}
	}

	public static void loadAmmo(QAMain main) {
		File folder = new File(main.getDataFolder(), AMMO);
		if (!folder.exists()) return;
		int items = 0;
		for (File f : itemFiles(folder)) {
			Ammo ammo = readAmmo(f);
			if (ammo == null) continue;
			QAMain.getItemRegistry().getAmmo().put(ammo.getItemData(), ammo);
			items++;
		}
		logLoaded(main, items, "Ammo types.");
	}

	/**
	 * @return The ammo of a file, which is not registered. Null if the file is invalid.
	 */
	public static Ammo readAmmo(File f) {
		QAMain main = QAMain.getInstance();
		AmmoDefinition def = load(main, f, AmmoDefinition::new, "Ammo");
		if (def == null || def.invalid) return null;
		if (QAMain.getConfiguration().features.verboseItemLogging)
			main.getLogger().info("-Loading AmmoType: " + def.name);
		String skullOwner = def.skullOwner;
		String customSkin = def.skullOwnerCustomUrl != null && !def.skullOwnerCustomUrl.equals(Ammo.NO_SKIN_STRING)
				? def.skullOwnerCustomUrl : null;

		MaterialStorage ms = MaterialStorage.getMS(material(def), def.id, def.variant, skullOwner, customSkin);
		ItemStack[] ingredients = Crafting.parseItemIngredients(def.craftingRequirements);
		String displayname = LocalUtils.colorize(def.displayNameOr(ChatColor.WHITE.toString()));
		List<String> lore = colorizedLore(def);
		double price = def.price != null ? def.price : 100;
		int maxStack = def.maxItemStack != null ? def.maxItemStack : 0;

		Ammo ammo = new Ammo(def.name, displayname, lore, ms, maxStack, false, 1, price, ingredients, def.piercingSeverity);
		ammo.setEnableShop(def.allowInShop && price > 0);
		ammo.setCustomLore(lore);
		ammo.setBallistics(def.ballistics::over);
		ammo.setArmorPiercing(def.armorPiercing);

		if (skullOwner != null)
			ammo.setSkullOwner(skullOwner);
		if (customSkin != null)
			ammo.setCustomSkin(customSkin);
		if (def.craftingReturnAmount != null)
			ammo.setCraftingReturn(def.craftingReturnAmount);
		return ammo;
	}

	private static ArmorObject createArmor(ArmorDefinition def, MaterialStorage ms, String displayName, ItemStack[] ingredients, int price) {
		Consumer<String> warn = error -> QAMain.getInstance().getLogger().warning(error + " in " + def.getFile().getName());
		ArmorSlot slot = ArmorSlot.byName(def.slot);
		if (slot == null) {
			warn.accept("Unknown armor slot " + def.slot);
			return null;
		}
		ArmorObject armor = new ArmorObject(def.name, displayName, colorizedLore(def), ingredients, ms, price);
		armor.setSlot(slot);
		if (def.covers != null)
			armor.setZones(HitZone.parse(def.covers, zone -> warn.accept("Unknown hit zone " + zone)));
		armor.setArmorClass(Math.max(1, def.armorClass));
		armor.setPlates(def.plates);
		armor.setProtection(def.protection);
		armor.setNegateHeadshots(def.stopsHeadshots);
		armor.setSpeed(def.speed);
		armor.setModel(def.model);
		armor.setEnableShop(def.allowInShop && price > 0);
		if (def.color != null) {
			try {
				armor.setColor(Color.fromRGB(Integer.parseInt(def.color.replace("#", ""), 16)));
			} catch (IllegalArgumentException e) {
				warn.accept("Invalid color " + def.color);
			}
		}
		return armor;
	}

	public static void loadArmor(QAMain main) {
		File folder = new File(main.getDataFolder(), ARMOR);
		if (!folder.exists()) return;
		int items = 0;
		for (File f : itemFiles(folder)) {
			ArmorObject armor = readArmor(f);
			if (armor == null) continue;
			QAMain.getItemRegistry().getArmor().put(armor.getItemData(), armor);
			items++;
		}
		logLoaded(main, items, "Armor types.");
	}

	/**
	 * @return The armor of a file, which is not registered. Null if the file is invalid.
	 */
	public static ArmorObject readArmor(File f) {
		QAMain main = QAMain.getInstance();
		ArmorDefinition def = load(main, f, ArmorDefinition::new, "Armor");
		if (def == null || def.invalid) return null;
		if (QAMain.getConfiguration().features.verboseItemLogging)
			main.getLogger().info("-Loading Armor: " + def.name);

		MaterialStorage ms = MaterialStorage.getMS(material(def), def.id, def.variant);
		ItemStack[] ingredients = Crafting.parseItemIngredients(def.craftingRequirements);
		String displayname = LocalUtils.colorize(def.displayNameOr(ChatColor.WHITE.toString()));
		int price = def.price != null ? def.price.intValue() : 100;

		if (def.slot != null) return createArmor(def, ms, displayname, ingredients, price);
		if (WeaponType.getByName(def.miscType) != WeaponType.HELMET) return null;
		Helmet helmet = new Helmet(def.name, displayname, colorizedLore(def), ingredients, ms, price, def.allowInShop && price > 0);
		helmet.setHeightMax(def.maxProtectionHeight);
		helmet.setHeightMin(def.minProtectionHeight);
		helmet.setProtection(def.protection);
		helmet.setNegateHeadshots(def.stopsHeadshots);
		return helmet;
	}

	public static void loadMisc(QAMain main) {
		File folder = new File(main.getDataFolder(), MISC);
		if (!folder.exists()) return;
		int items = 0;
		for (File f : itemFiles(folder)) {
			MiscDefinition def = load(main, f, MiscDefinition::new, "Misc");
			if (def == null || def.invalid) continue;
			if (QAMain.getConfiguration().features.verboseItemLogging)
				main.getLogger().info("-Loading Misc: " + def.name);

			MaterialStorage ms = MaterialStorage.getMS(material(def), def.id, def.variant);
			ItemStack[] ingredients = Crafting.parseItemIngredients(def.craftingRequirements);
			String displayname = LocalUtils.colorize(def.displayNameOr(ChatColor.WHITE.toString()));
			List<String> lore = colorizedLore(def);
			int price = def.price != null ? def.price.intValue() : 100;
			items++;

			MiscItemFactory factory = MiscItemManager.getFactory(def.miscType);
			if (factory == null) continue;
			CustomBaseObject base = factory.create(def, ms, displayname, lore, ingredients, price);
			QAMain.getItemRegistry().getMisc().put(ms, base);

			base.setCustomLore(lore);
			base.setIngredients(ingredients);
			base.setEnableShop(def.allowInShop && price > 0);
			if (def.maxItemStack != null)
				base.setMaxItemStack(def.maxItemStack);
			if (base instanceof ThrowableItems && def.throwSpeed != null)
				((ThrowableItems) base).setThrowSpeed(def.throwSpeed);
			if (base instanceof Grenade && def.fuseTime != null)
				((Grenade) base).setFuseTicks((int) Math.round(def.fuseTime * 20));
			if (base instanceof SmokeGrenades && def.useModernParticles != null)
				((SmokeGrenades) base).setUseModernParticles(def.useModernParticles);
		}
		logLoaded(main, items, "Misc.");
	}

	public static void loadGuns(QAMain main) {
		File folder = new File(main.getDataFolder(), GUNS);
		if (!folder.exists()) return;
		int items = 0;
		File[] files = folder.listFiles();
		if (files == null) return;
		for (File f : files) {
			YamlConfiguration raw = YamlConfiguration.loadConfiguration(f);
			if (CrackshotLoader.isCrackshotGun(raw)) {
				main.getLogger().info("-Converting Crackshot: " + f.getName());
				List<Gun> guns = CrackshotLoader.loadCrackshotGuns(raw);
				CrackshotLoader.createYMLForGuns(guns, main.getDataFolder());
				continue;
			}
			loadGuns(main, f);
			items++;
		}
		logLoaded(main, items, "Gun types.");
	}

	public static void loadGuns(QAMain main, File f) {
		if (!f.getName().contains("yml")) return;
		Gun gun = readGun(f);
		if (gun != null)
			QAMain.getItemRegistry().getGuns().put(gun.getItemData(), gun);
	}

	/**
	 * @return The gun of a file, which is not registered. Null if the file is invalid.
	 */
	public static Gun readGun(File f) {
		QAMain main = QAMain.getInstance();
		GunDefinition def = load(main, f, GunDefinition::new, "Gun");
		if (def == null || def.invalid) return null;
		if (QAMain.getConfiguration().features.verboseItemLogging)
			main.getLogger().info("-Loading Gun: " + def.name);

		WeaponType type = parseWeaponType(main, def);
		if (type == null || !type.isGun()) return null;

		MaterialStorage ms = MaterialStorage.getMS(material(def), def.id, def.variant);
		Gun g = new Gun(def.name, ms);
		g.setDisplayname(LocalUtils.colorize(def.displayNameOr(ChatColor.GOLD.toString())));
		g.setCustomLore(colorizedLore(def));
		g.setIngredients(Crafting.parseItemIngredients(def.craftingRequirements));
		g.setWeaponType(type);
		applyGunSettings(g, def);
		return g;
	}

	public static void loadAttachments(QAMain main) {
		File folder = new File(main.getDataFolder(), ATTACHMENTS);
		if (!folder.exists()) return;
		int items = 0;
		for (File f : itemFiles(folder)) {
			AttachmentDefinition def = load(main, f, AttachmentDefinition::new, "Attachment");
			if (def == null || def.invalid) continue;
			if (def.contains("slot")) {
				if (loadGunAttachment(main, f)) items++;
				continue;
			}
			if (QAMain.getConfiguration().features.verboseItemLogging)
				main.getLogger().info("-Loading Attachment: " + def.name);

			MaterialStorage ms = MaterialStorage.getMS(material(def), def.id, def.variant);

			MaterialStorage baseGun = null;
			for (Gun gun : QAMain.getItemRegistry().getGuns().values()) {
				if (gun.getName().equalsIgnoreCase(def.baseGun))
					baseGun = gun.getItemData();
			}
			if (baseGun == null) {
				main.getLogger().info("--Failed to load " + def.name + " attachment because the base \"" + def.baseGun + "\" does not exist.");
				continue;
			}

			AttachmentBase attach = new AttachmentBase(baseGun, ms, def.name, LocalUtils.colorize(def.displayNameOr(ChatColor.GOLD.toString())));
			QAMain.getItemRegistry().getGuns().put(ms, attach);
			items++;

			attach.setCustomLore(colorizedLore(def));
			attach.setIngredientsRaw(Crafting.parseIngredients(def.craftingRequirements));
			applyGunSettings(attach, def);
		}
		logLoaded(main, items, "Attachment types.");
	}

	/**
	 * Loads an attachment that is mounted on a slot of a gun.
	 */
	private static boolean loadGunAttachment(QAMain main, File file) {
		GunAttachmentDefinition def = load(main, file, GunAttachmentDefinition::new, "Attachment");
		if (def == null) return false;

		AttachmentSlot slot = AttachmentSlot.get(def.slot);
		if (slot == null) {
			main.getLogger().warning("Unknown attachment slot " + def.slot + " in " + file.getName());
			return false;
		}
		AttachmentFactory factory = AttachmentTypes.get(def.type);
		if (factory == null) {
			main.getLogger().warning("Unknown attachment type " + def.type + " in " + file.getName());
			return false;
		}

		MaterialStorage ms = MaterialStorage.getMS(material(def), def.id, def.variant);
		Attachment attachment = factory.create(new AttachmentSettings(def, slot, ms, LocalUtils.colorize(def.displayNameOr(ChatColor.WHITE.toString())),
				colorizedLore(def), error -> main.getLogger().warning("Attachment " + file.getName() + ": " + error)));
		attachment.setIngredientsRaw(Crafting.parseIngredients(def.craftingRequirements));
		attachment.setPrice(def.price != null ? def.price : 500);
		attachment.setEnableShop(def.allowInShop && attachment.getPrice() > 0);
		if (def.maxItemStack != null)
			attachment.setMaxItemStack(def.maxItemStack);
		QAMain.getItemRegistry().addAttachment(attachment);
		return true;
	}

	private static void applyHandling(Gun g, GunDefinition def) {
		Consumer<String> warn = error -> QAMain.getInstance().getLogger().warning(error + " in " + def.getFile().getName());
		if (def.fireModes != null)
			g.setFireModes(FireMode.parse(def.fireModes, mode -> warn.accept("Unknown fire mode " + mode)));
		if (def.burstSize != null)
			g.setBurstSize(def.burstSize);
		if (def.jamMultiplier != null)
			g.setJamMultiplier(def.jamMultiplier);
		if (def.overheating.shots != null && def.overheating.shots > 0)
			g.setOverheating(new Overheating(def.overheating.shots, def.overheating.cooldown));

		if (QAMain.getConfiguration().weapons.recoil.patterns && g.isAutomatic())
			g.setRecoilPattern(RecoilPattern.preset(g.getWeaponType()));
		if (def.recoilPattern != null && !def.recoilPattern.isEmpty()) {
			try {
				g.setRecoilPattern(RecoilPattern.parse(def.recoilPattern));
			} catch (IllegalArgumentException e) {
				warn.accept("Invalid recoil-pattern: " + e.getMessage());
			}
		}
	}

	@SuppressWarnings("unchecked")
	private static void applyGunSettings(Gun g, GunDefinition def) {
		Ammo baseAmmo = g.getAmmoType();
		if (def.ammoType != null)
			g.setAmmo(AmmoType.getAmmo(def.ammoType));
		// Variants already have the ballistics of their base gun, with its ammo
		Ballistics ballistics = g instanceof AttachmentBase ? g.getBallistics()
				: QAMain.getConfiguration().weapons.realisticBallistics ? Ballistics.preset(g.getWeaponType()) : Ballistics.INSTANT;
		if (g.getAmmoType() != null && g.getAmmoType() != baseAmmo)
			ballistics = g.getAmmoType().applyBallistics(ballistics);
		g.setBallistics(def.ballistics.over(ballistics));
		if (def.attachmentSlots != null)
			g.setAttachmentSlots(AttachmentSlot.parse(def.attachmentSlots,
					slot -> QAMain.getInstance().getLogger().warning("Unknown attachment slot " + slot + " in " + def.getFile().getName())));
		if (def.sway.defaultValue != null)
			g.setSway(def.sway.defaultValue);
		if (def.sway.defaultMultiplier != null)
			g.setSwayMultiplier(def.sway.defaultMultiplier);
		if (def.enableIronSights != null)
			g.setHasIronsights(def.enableIronSights);
		if (def.maxBullets != null)
			g.setMaxBullets(def.maxBullets);
		if (def.damage != null)
			g.setDurabilityDamage(def.damage.floatValue());
		if (def.durability != null)
			g.setDuribility(def.durability);
		if (def.repairItem != null)
			g.setRepairItem(def.repairItem);
		if (def.repairAmount != null)
			g.setRepairAmount(def.repairAmount);
		if (def.price != null)
			g.setPrice(def.price);
		if (def.contains("allow-in-shop"))
			g.setEnableShop(def.allowInShop);
		if (def.allowCrafting != null)
			g.setEnableCrafting(def.allowCrafting);
		if (def.automatic != null)
			g.setAutomatic(def.automatic);
		if (def.enableBetterModelScopes != null)
			g.enableBetterAimingAnimations(def.enableBetterModelScopes);

		if (def.sway.sneakModifier != null)
			g.setEnableSwaySneakModifier(def.sway.sneakModifier);
		if (def.sway.moveModifier != null)
			g.setEnableSwayMovementModifier(def.sway.moveModifier);
		if (def.sway.runModifier != null)
			g.setEnableSwayRunModifier(def.sway.runModifier);
		if (def.sway.unscopedModifier != null)
			g.setSwayUnscopedMultiplier(def.sway.unscopedModifier);
		if (def.destructableMaterials != null) {
			g.getBreakableMaterials().clear();
			g.getBreakableMaterials().addAll(getMaterials(def.destructableMaterials));
		}

		g.setSounds(weaponSounds(g, def));
		if (def.weaponSoundsVolume != null)
			g.setVolume(def.weaponSoundsVolume);

		if (def.addMuzzleSmoke != null)
			g.setUseMuzzleSmoke(def.addMuzzleSmoke);
		if (def.delayForReload != null)
			g.setReloadingTimeInSeconds(def.delayForReload);

		if (def.dropGlowColor != null && !def.dropGlowColor.equals("none")) {
			ChatColor color = ChatColor.WHITE;
			for (ChatColor c : ChatColor.values())
				if (c.name().equals(def.dropGlowColor)) {
					color = c;
					break;
				}
			g.setGlow(color);
		}

		if (def.customProjectiles.projectileType != null) {
			g.setCustomProjectile(def.customProjectiles.projectileType);
			if (def.customProjectiles.explosionRadius != null)
				g.setExplosionRadius(def.customProjectiles.explosionRadius);
			if (def.customProjectiles.velocity != null)
				g.setRealtimeVelocity(def.customProjectiles.velocity);
			if (def.customProjectiles.explosionKnockback != null)
				g.setExplosionKnockback(def.customProjectiles.explosionKnockback);
		}

		if (def.recoil != null)
			g.setRecoil(def.recoil);
		if (def.headshotMultiplier != null)
			g.setHeadshotMultiplier(def.headshotMultiplier);
		if (def.unlimitedAmmo != null)
			g.setUnlimitedAmmo(def.unlimitedAmmo);
		if (def.lightLevelOnShoot != null)
			g.setLightOnShoot(def.lightLevelOnShoot);
		if (def.fireRate != null)
			g.setFireRate(def.fireRate);
		if (def.reloadingHandler != null) {
			g.setReloadingHandler(ReloadingManager.getHandler(def.reloadingHandler));
			if (g.getReloadingingHandler() != null)
				g.setReloadingSound(g.getReloadingingHandler().getDefaultReloadingSound());
		}
		if (def.chargingHandler != null && !def.chargingHandler.equals("none")) {
			g.setChargingHandler(ChargingManager.getHandler(def.chargingHandler));
			if (g.getChargingHandler() != null)
				g.setChargingSound(g.getChargingHandler().getDefaultChargingSound());
		}
		if (def.delayForShoot != null)
			g.setDelayBetweenShots(def.delayForShoot);
		if (def.delayForSwitch != null)
			g.setSwitchDelay(def.delayForSwitch);
		if (def.bulletsPerShot != null)
			g.setBulletsPerShot(def.bulletsPerShot);
		if (def.maxBulletDistance != null)
			g.setMaxDistance(def.maxBulletDistance);
		if (def.version18Support != null)
			g.set18Supported(def.version18Support);
		if (def.nightVisionOnScope != null)
			g.setNightVision(def.nightVisionOnScope);
		if (def.primaryWeapon != null)
			g.setIsPrimary(def.primaryWeapon);
		if (def.zoomLevel != null)
			g.setZoomLevel(def.zoomLevel);
		if (def.firingKnockback != null)
			g.setKnockbackPower(def.firingKnockback);
		if (def.slownessOnEquip != null)
			g.setSlownessPower(def.slownessOnEquip);
		if (def.reloadingSound != null)
			g.setReloadingSound(def.reloadingSound);
		if (def.chargingSound != null)
			g.setChargingSound(def.chargingSound);
		if (def.maxItemStack != null)
			g.setMaxItemStack(def.maxItemStack);
		if (def.killedByMessage != null && !def.killedByMessage.equals(GENERATED_DEATH_MESSAGE))
			g.setDeathMessage(LocalUtils.colorize(def.killedByMessage));

		GunDefinition.Particles particles = def.particles;
		if (particles.bulletParticle != null || particles.bulletParticleR != null) {
			Material particleMaterial = Material.matchMaterial(particles.bulletParticleMaterial);
			if (particleMaterial == null)
				particleMaterial = Material.COAL_BLOCK;
			Particle particle = null;
			if (particles.bulletParticle != null) {
				try {
					particle = Particle.valueOf(particles.bulletParticle);
				} catch (IllegalArgumentException e) {
					// Same as before: an unknown particle disables the gun's particles
					QAMain.getInstance().getLogger().warning("Unknown particle " + particles.bulletParticle + " in " + def.getFile().getName());
					return;
				}
			}
			g.setParticles(particle, particles.bulletParticleR != null ? particles.bulletParticleR : 1.0,
					particles.bulletParticleG, particles.bulletParticleB, particleMaterial, particles.bulletParticleData);
		}
		// Last, as it depends on how the gun fires
		applyHandling(g, def);
	}

	@SuppressWarnings("unchecked")
	private static List<String> weaponSounds(Gun g, GunDefinition def) {
		if (def.contains("weapon-sounds")) {
			if (def.weaponSounds instanceof String)
				return new ArrayList<>(Collections.singletonList((String) def.weaponSounds));
			if (def.weaponSounds instanceof List)
				return (List<String>) def.weaponSounds;
			return null;
		}
		String sound = WeaponSounds.GUN_MEDIUM.getSoundName();
		if (g.getWeaponType() == WeaponType.PISTOL || g.getWeaponType() == WeaponType.SMG)
			sound = WeaponSounds.GUN_SMALL.getSoundName();
		if (g.getWeaponType() == WeaponType.SHOTGUN || g.getWeaponType() == WeaponType.SNIPER)
			sound = WeaponSounds.GUN_BIG.getSoundName();
		if (g.getWeaponType() == WeaponType.RPG)
			sound = WeaponSounds.WARHEAD_LAUNCH.getSoundName();
		if (g.getWeaponType() == WeaponType.LAZER)
			sound = WeaponSounds.LAZERSHOOT.getSoundName();
		return new ArrayList<>(Collections.singletonList(sound));
	}

	private static WeaponType parseWeaponType(QAMain main, GunDefinition def) {
		if (def.weaponType == null) {
			main.getLogger().warning("Gun file " + def.getFile().getName() + " has no weapon-type");
			return null;
		}
		try {
			return WeaponType.valueOf(def.weaponType);
		} catch (IllegalArgumentException e) {
			main.getLogger().warning("Unknown weapon-type " + def.weaponType + " in " + def.getFile().getName());
			return null;
		}
	}

	/**
	 * @return The item material: DIAMOND_AXE when the file has none, as before.
	 */
	private static Material material(ItemDefinition def) {
		if (def.material == null)
			return Material.DIAMOND_AXE;
		Material material = Material.matchMaterial(def.material);
		if (material == null)
			QAMain.getInstance().getLogger().warning("Unknown material " + def.material + " in " + def.getFile().getName());
		return material;
	}

	private static List<String> colorizedLore(ItemDefinition def) {
		List<String> lore = new ArrayList<>();
		if (def.lore != null)
			for (String line : def.lore)
				lore.add(LocalUtils.colorize(line));
		return lore;
	}

	/**
	 * Loads and migrates an item file, logging errors with the file they come from.
	 */
	private static <T extends ItemDefinition> T load(QAMain main, File file, Function<File, T> factory, String kind) {
		try {
			T def = factory.apply(file);
			def.load();
			return def;
		} catch (RuntimeException e) {
			main.getLogger().log(Level.SEVERE, "Could not load " + kind.toLowerCase(Locale.ROOT) + " file " + file.getPath(), e);
			return null;
		}
	}

	private static List<File> itemFiles(File folder) {
		List<File> files = new ArrayList<>();
		File[] list = folder.listFiles();
		if (list == null) return files;
		for (File f : list)
			if (f.getName().contains("yml"))
				files.add(f);
		return files;
	}

	private static void logLoaded(QAMain main, int items, String what) {
		if (!QAMain.getConfiguration().features.verboseItemLogging)
			main.getLogger().info("-Loaded " + items + " " + what);
	}

	public static @NotNull List<Material> getMaterials(@NotNull List<String> list) {
		List<Material> materials = new ArrayList<>();
		for (String s : list) {
			if (s.equals("MATERIAL_NAME_HERE")) continue;
			Material material = Material.getMaterial(s.toUpperCase(Locale.ROOT));
			if (material == null) {
				QAMain.getInstance().getLogger().warning("Invalid material name: " + s + ".");
				continue;
			}
			materials.add(material);
		}
		return materials;
	}
}
