package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.ammo.Ammo;
import me.zombie_striker.qg.armor.ArmorObject;
import me.zombie_striker.qg.armor.ArmorSlot;
import me.zombie_striker.qg.attachments.AttachmentSlot;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.ballistics.Ballistics;
import me.zombie_striker.qg.guns.utils.WeaponSounds;
import me.zombie_striker.qg.guns.utils.WeaponType;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The settings of each kind of item, by tab.
 */
final class EditorFields {
    private static final double MAX = 1_000_000;

    static final List<EditorTab> GUN = Collections.unmodifiableList(Arrays.asList(
            new EditorTab("General", XMaterial.NAME_TAG,
                    text("display-name", XMaterial.NAME_TAG),
                    lore(),
                    model(),
                    new ChoiceField("weapon-type", XMaterial.CROSSBOW, false, EditorFields::gunTypes, gun(g -> String.valueOf(g.getWeaponType()))),
                    new ChoiceField("ammo-type", XMaterial.ARROW, false, EditorFields::ammoNames, gun(g -> g.getAmmoType() == null ? null : g.getAmmoType().getName())),
                    toggle("unlimited-ammo", XMaterial.SPECTRAL_ARROW, gun(Gun::hasUnlimitedAmmo)),
                    price(),
                    toggle("allow-in-shop", XMaterial.EMERALD, CustomBaseObject::isEnableShop),
                    toggle("allow-crafting", XMaterial.CRAFTING_TABLE, CustomBaseObject::isEnableCrafting),
                    whole("durability", XMaterial.ANVIL, 10, 1, gun(Gun::getDurability)),
                    toggle("primary-weapon", XMaterial.IRON_SWORD, gun(Gun::isPrimaryWeapon)),
                    new ListField("attachment-slots", XMaterial.SPYGLASS, ',', gun(EditorFields::attachmentSlots)),
                    text("killed-by-message", XMaterial.SKELETON_SKULL)),
            new EditorTab("Shooting", XMaterial.TARGET,
                    decimal("damage", XMaterial.IRON_SWORD, 0.5, 0, gun(Gun::getDamage)),
                    decimal("headshot-multiplier", XMaterial.PLAYER_HEAD, 0.1, 0, gun(Gun::getHeadshotMultiplier)),
                    whole("max-bullets", XMaterial.CHEST, 1, 1, gun(Gun::getMaxBullets)),
                    whole("max-bullet-distance", XMaterial.SPYGLASS, 5, 1, gun(Gun::getMaxDistance)),
                    whole("bullets-per-shot", XMaterial.GUNPOWDER, 1, 1, gun(Gun::getBulletsPerShot)),
                    toggle("automatic", XMaterial.REPEATER, gun(Gun::isAutomatic)),
                    whole("fire-rate", XMaterial.CLOCK, 1, 1, gun(Gun::getFireRate)),
                    decimal("delay-for-shoot", XMaterial.STONE_BUTTON, 0.05, 0, gun(Gun::getDelayBetweenShotsInSeconds)),
                    decimal("delay-for-reload", XMaterial.HOPPER, 0.1, 0, gun(Gun::getReloadTime)),
                    decimal("delay-for-switch", XMaterial.LEATHER_BOOTS, 0.1, 0, gun(Gun::getSwitchDelay)),
                    new ListField("fire-modes", XMaterial.LEVER, ',', gun(Gun::getFireModes)),
                    whole("burst-size", XMaterial.FIREWORK_ROCKET, 1, 1, gun(Gun::getBurstSize)),
                    new ChoiceField("weapon-sounds", XMaterial.NOTE_BLOCK, true, EditorFields::sounds, gun(Gun::getWeaponSounds)),
                    decimal("weapon-sounds-volume", XMaterial.JUKEBOX, 0.5, 0, gun(Gun::getVolume)),
                    whole("light-level-on-shoot", XMaterial.TORCH, 1, 0, gun(Gun::getLightOnShoot)),
                    toggle("add-muzzle-smoke", XMaterial.CAMPFIRE, gun(Gun::useMuzzleSmoke))),
            new EditorTab("Handling", XMaterial.FEATHER,
                    decimal("recoil", XMaterial.PISTON, 0.1, 0, gun(Gun::getRecoil)),
                    new ChoiceField("recoil-pattern", XMaterial.LADDER, true, () -> Arrays.asList("vertical", "rifle", "smg", "heavy"), none()),
                    decimal("sway.default-value", XMaterial.STRING, 0.01, 0, gun(Gun::getSway)),
                    decimal("sway.default-multiplier", XMaterial.LEAD, 0.1, 0, gun(Gun::getMovementMultiplier)),
                    decimal("sway.unscoped-modifier", XMaterial.COBWEB, 0.1, 0, gun(Gun::getSwayUnscopedMultiplier)),
                    toggle("sway.sneak-modifier", XMaterial.LEATHER_LEGGINGS, gun(Gun::isEnableSwaySneakModifier)),
                    toggle("sway.move-modifier", XMaterial.LEATHER_BOOTS, gun(Gun::isEnableSwayMovementModifier)),
                    toggle("sway.run-modifier", XMaterial.GOLDEN_BOOTS, gun(Gun::isEnableSwayRunModifier)),
                    toggle("enable-iron-sights", XMaterial.IRON_INGOT, gun(Gun::hasIronSights)),
                    whole("zoom-level", XMaterial.SPYGLASS, 1, 0, gun(Gun::getZoomWhenIronSights)),
                    toggle("night-vision-on-scope", XMaterial.GOLDEN_CARROT, gun(Gun::hasnightVision)),
                    whole("slowness-on-equip", XMaterial.SOUL_SAND, 1, 0, gun(Gun::getSlownessPower)),
                    decimal("firing-knockback", XMaterial.SLIME_BALL, 0.1, 0, gun(Gun::getKnockbackPower)),
                    whole("overheating.shots", XMaterial.BLAZE_POWDER, 1, 0, none()),
                    decimal("overheating.cooldown", XMaterial.SNOWBALL, 0.5, 0.5, none()),
                    decimal("jam-multiplier", XMaterial.IRON_BARS, 0.1, 0, gun(Gun::getJamMultiplier))),
            ballistics(gun(g -> g))));

    static final List<EditorTab> AMMO = Collections.unmodifiableList(Arrays.asList(
            new EditorTab("General", XMaterial.NAME_TAG,
                    text("display-name", XMaterial.NAME_TAG),
                    lore(),
                    model(),
                    price(),
                    toggle("allow-in-shop", XMaterial.EMERALD, CustomBaseObject::isEnableShop),
                    whole("max-item-stack", XMaterial.CHEST, 1, 1, CustomBaseObject::getMaxItemStack),
                    whole("crafting-return-amount", XMaterial.CRAFTING_TABLE, 1, 1, CustomBaseObject::getCraftingReturn),
                    whole("armor-piercing", XMaterial.IRON_CHESTPLATE, 1, 0, item -> ((Ammo) item).getArmorPiercing()),
                    decimal("piercing-severity", XMaterial.REDSTONE, 0.5, 0, item -> ((Ammo) item).getPiercingDamage())),
            ballistics(none())));

    static final List<EditorTab> ARMOR = Collections.singletonList(
            new EditorTab("General", XMaterial.NAME_TAG,
                    text("display-name", XMaterial.NAME_TAG),
                    lore(),
                    model(),
                    new ChoiceField("slot", XMaterial.ARMOR_STAND, false,
                            () -> lowerCase(Arrays.stream(ArmorSlot.values())), armor(a -> lowerCase(a.getSlot()))),
                    whole("armor-class", XMaterial.IRON_CHESTPLATE, 1, 0, armor(ArmorObject::getArmorClass)),
                    whole("plates", XMaterial.IRON_INGOT, 10, 0, armor(ArmorObject::getPlates)),
                    new ListField("covers", XMaterial.LEATHER_CHESTPLATE, ',', none()),
                    whole("protection", XMaterial.SHIELD, 1, 0, armor(ArmorObject::getProtection)),
                    toggle("stops-headshots", XMaterial.IRON_HELMET, armor(ArmorObject::getNegateHeadshots)),
                    new NumberField("speed", XMaterial.SUGAR, 0.01, -1, 1, none()),
                    text("color", XMaterial.RED_DYE),
                    text("model", XMaterial.PAINTING),
                    price(),
                    toggle("allow-in-shop", XMaterial.EMERALD, CustomBaseObject::isEnableShop)));

    private EditorFields() {
    }

    private static EditorTab ballistics(Function<CustomBaseObject, Object> toGun) {
        return new EditorTab("Ballistics", XMaterial.ARROW,
                decimal("ballistics.speed", XMaterial.ARROW, 10, 0, ballistics(toGun, b -> b.getSpeed())),
                decimal("ballistics.gravity", XMaterial.ANVIL, 0.5, 0, ballistics(toGun, b -> b.getGravity())),
                new NumberField("ballistics.drag", XMaterial.FEATHER, 0.01, 0, 1, ballistics(toGun, b -> b.getDrag())),
                decimal("ballistics.penetration", XMaterial.OAK_PLANKS, 0.5, 0, ballistics(toGun, b -> b.getPenetration())),
                new NumberField("ballistics.ricochet-chance", XMaterial.SLIME_BALL, 0.05, 0, 1, ballistics(toGun, b -> b.getRicochetChance())),
                toggle("ballistics.tracer", XMaterial.GLOWSTONE_DUST, ballistics(toGun, b -> b.isTracer())),
                decimal("ballistics.falloff.start", XMaterial.LIME_DYE, 5, 0, ballistics(toGun, b -> b.getFalloffStart())),
                decimal("ballistics.falloff.end", XMaterial.RED_DYE, 5, 0, ballistics(toGun, b -> b.getFalloffEnd())),
                new NumberField("ballistics.falloff.damage", XMaterial.IRON_SWORD, 0.05, 0, 1, ballistics(toGun, b -> b.getFalloffDamage())));
    }

    private static Function<CustomBaseObject, Object> ballistics(Function<CustomBaseObject, Object> toGun,
                                                                  Function<Ballistics, Object> getter) {
        return item -> {
            Object gun = toGun.apply(item);
            return gun instanceof Gun ? getter.apply(((Gun) gun).getBallistics()) : null;
        };
    }

    private static EditorField lore() {
        return new ListField("lore", XMaterial.WRITABLE_BOOK, '|', none());
    }

    private static EditorField price() {
        return decimal("price", XMaterial.GOLD_INGOT, 10, 0, CustomBaseObject::getPrice);
    }

    /** The custom model data, which is what the resourcepack uses to find the model. */
    private static EditorField model() {
        return whole("id", XMaterial.PAINTING, 1, 0, item -> item.getItemData().getData());
    }

    private static EditorField text(String path, XMaterial icon) {
        return new TextField(path, icon, none());
    }

    private static EditorField toggle(String path, XMaterial icon, Function<CustomBaseObject, Object> fallback) {
        return new ToggleField(path, icon, fallback);
    }

    private static EditorField whole(String path, XMaterial icon, int step, int min, Function<CustomBaseObject, Object> fallback) {
        return new NumberField(path, icon, step, min, MAX, fallback);
    }

    private static EditorField decimal(String path, XMaterial icon, double step, double min, Function<CustomBaseObject, Object> fallback) {
        return new NumberField(path, icon, step, min, MAX, fallback);
    }

    private static Function<CustomBaseObject, Object> gun(Function<Gun, Object> getter) {
        return item -> getter.apply((Gun) item);
    }

    private static Function<CustomBaseObject, Object> armor(Function<ArmorObject, Object> getter) {
        return item -> getter.apply((ArmorObject) item);
    }

    private static Function<CustomBaseObject, Object> none() {
        return item -> null;
    }

    /** Without the slots that every gun has, as removing them does nothing. */
    private static List<AttachmentSlot> attachmentSlots(Gun gun) {
        return gun.getAttachmentSlots().stream().filter(slot -> !slot.isCosmetic()).collect(Collectors.toList());
    }

    private static List<String> gunTypes() {
        return Arrays.stream(WeaponType.values()).filter(WeaponType::isGun).map(Enum::name).collect(Collectors.toList());
    }

    private static List<String> ammoNames() {
        return QAMain.getItemRegistry().getAmmo().values().stream().map(CustomBaseObject::getName).sorted().collect(Collectors.toList());
    }

    private static List<String> sounds() {
        return Arrays.stream(WeaponSounds.values()).map(WeaponSounds::getSoundName).collect(Collectors.toList());
    }

    private static List<String> lowerCase(Stream<? extends Enum<?>> values) {
        return values.map(EditorFields::lowerCase).collect(Collectors.toList());
    }

    private static String lowerCase(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
