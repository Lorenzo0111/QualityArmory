package me.zombie_striker.qg.guns;

import com.cryptomorin.xseries.XPotion;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.CustomItemManager;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.customitemmanager.OLD_ItemFact;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.ammo.Ammo;
import me.zombie_striker.qg.api.QAWeaponPrepareShootEvent;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.attachments.AttachmentSlot;
import me.zombie_striker.qg.guns.ballistics.Ballistics;
import me.zombie_striker.qg.guns.chargers.ChargingHandler;
import me.zombie_striker.qg.guns.handling.*;
import me.zombie_striker.qg.guns.parts.GunLoadout;
import me.zombie_striker.qg.guns.parts.GunPart;
import me.zombie_striker.qg.guns.parts.StatModifier;
import me.zombie_striker.qg.guns.projectiles.ProjectileManager;
import me.zombie_striker.qg.guns.projectiles.RealtimeCalculationProjectile;
import me.zombie_striker.qg.guns.reloaders.ReloadingHandler;
import me.zombie_striker.qg.guns.utils.GunRefillerRunnable;
import me.zombie_striker.qg.guns.utils.GunUtil;
import me.zombie_striker.qg.guns.utils.WeaponSounds;
import me.zombie_striker.qg.guns.utils.WeaponType;
import me.zombie_striker.qg.handlers.IronsightsHandler;
import me.zombie_striker.qg.handlers.Update19OffhandChecker;
import me.zombie_striker.qg.hooks.NBTHook;
import me.zombie_striker.qg.items.ItemState;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.FoliaRunnable;
import me.zombie_striker.qg.utils.LocalUtils;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public class Gun extends CustomBaseObject implements Comparable<Gun> {

    private static final String CALCTEXT = ChatColor.DARK_GRAY + "qadata:";
    public ChatColor glowEffect = null;
    public boolean unlimitedAmmo = false;
    // This refers to the last time a gun was shot by a player, on a per-gun basis.
    // Doing this should prevent players from fast-switching to get around
    // bullet-delays
    public HashMap<UUID, Long> lastshot = new HashMap<>();
    boolean supports18 = false;
    boolean nightVisionOnScope = false;
    RealtimeCalculationProjectile customProjectile = null;
    double velocity = 2;
    double explosionRadius = 10;
    double explosionKnockback = 0;
    double recoil = 1;
    private WeaponType type;
    private boolean hasIronSights;
    private int zoomLevel = 0;
    private Ammo ammotype;
    private double acc;
    private double swaymultiplier = 2;
    private double swayUnscopedMultiplier = 1;
    private int maxbull;
    private float damage;
    private int durib = 1000;
    private String repairItem = null;
    private int repairAmount = -1;
    private boolean isAutomatic;
    private double headshotMultiplier = 2;
    private boolean isPrimaryWeapon = true;
    private boolean useOffhandOverride = true;
    private List<String> weaponSounds;
    private double volume = 4;
    private double delayBetweenShots = 0.25;
    private double switchDelay = -1;
    private int shotsPerBullet = 1;
    private int firerate = 1;
    private double reloadTime = 1.5;
    private ChargingHandler ch = null;
    private ReloadingHandler rh = null;
    private boolean enableSwayMovementModifier = true;
    private boolean enableSwaySneakModifier = true;
    private boolean enableSwayRunModifier = true;
    private int maxDistance = 150;
    private Particle particle = null;
    private int particle_data = 1;
    private double particle_r = 1;
    private double particle_g = 1;
    private double particle_b = 1;
    private Material particle_material = Material.COAL_BLOCK;
    private int lightl = 20;
    private boolean enableMuzzleSmoke = false;
    private double knockbackPower = 0;
    private int slownessPower = 0;
    private final List<Material> breakableMaterials = new ArrayList<>();

    private String reloadingSound = WeaponSounds.RELOAD_MAG_OUT.getSoundName();
    private String chargingSound = WeaponSounds.RELOAD_BOLT.getSoundName();

    private Ballistics ballistics = Ballistics.INSTANT;
    private RecoilPattern recoilPattern = RecoilPattern.VERTICAL;
    /** Null if the gun can't overheat. */
    private Overheating overheating;
    private double jamMultiplier = 1;
    /** Null to use the modes the gun type implies. */
    private List<FireMode> fireModes;
    /** Null while the item uses the mode of its type. */
    private FireMode fireMode;
    /** How many shots a burst has, or 0 to use the bullets per shot. */
    private int burstSize = 0;

    /** Null to use the slots of the weapon type. */
    private Set<AttachmentSlot> attachmentSlots;

    /** How many customized copies of a gun are kept before starting over. */
    private static final int MAX_ASSEMBLED = 512;
    /** The gun type this is a customized copy of, or this gun if it is the type. */
    private Gun baseType = this;
    private GunLoadout loadout = GunLoadout.EMPTY;
    private List<GunPart> parts = Collections.emptyList();
    /** What the resourcepack draws on the gun, by the index each kind of part uses. */
    private final Map<Integer, String> modelParts = new LinkedHashMap<>();
    private final Map<GunLoadout, Gun> assembled = new ConcurrentHashMap<>();

    /** Null to use the death message of the messages file. */
    private String killedByMessage;

    private Map<UUID, Long> lastRMB = new ConcurrentHashMap<>();

    @Deprecated
    public Gun(String name, MaterialStorage id, WeaponType type, boolean h, Ammo am, double acc, double swaymult,
               int maxBullets, float damage, boolean isAutomatic, int durib, String ws, double cost,
               ItemStack[] ing) {
        this(name, id, type, h, am, acc, swaymult, maxBullets, damage, isAutomatic, durib, ws,
                null, ChatColor.GOLD + name, cost, ing);
    }

    @Deprecated
    public Gun(String name, MaterialStorage id, WeaponType type, boolean h, Ammo am, double acc, double swaymult,
               int maxBullets, float damage, boolean isAutomatic, int durib, WeaponSounds ws, double cost,
               ItemStack[] ing) {
        this(name, id, type, h, am, acc, swaymult, maxBullets, damage, isAutomatic, durib, ws, null,
                ChatColor.GOLD + name, cost, ing);
    }

    @Deprecated
    public Gun(String name, MaterialStorage id, WeaponType type, boolean h, Ammo am, double acc, double swaymult,
               int maxBullets, float damage, boolean isAutomatic, int durib, WeaponSounds ws, List<String> extralore,
               String displayname, double cost, ItemStack[] ing) {
        this(name, id, type, h, am, acc, swaymult, maxBullets, damage, isAutomatic, durib, ws.getSoundName(),
                extralore, displayname, cost, ing);
    }

    @Deprecated
    public Gun(String name, MaterialStorage id, WeaponType type, boolean h, Ammo am, double acc, double swaymult,
               int maxBullets, float damage, boolean isAutomatic, int durib, String ws, List<String> extralore,
               String displayname, double cost, ItemStack[] ing) {
        super(name, id, LocalUtils.colorize(displayname), extralore, true);
        this.type = type;
        this.hasIronSights = h;
        this.ammotype = am;
        this.setIngredients(ing);
        this.acc = acc;
        this.maxbull = maxBullets;
        this.damage = damage;
        this.durib = durib;
        this.swaymultiplier = swaymult;
        this.isAutomatic = isAutomatic;
        this.weaponSounds = new ArrayList<String>();
        this.weaponSounds.add(ws);

        this.setPrice(cost);

        //this.extralore = extralore;
        //this.displayname = LocalUtils.colorize(displayname);
    }

    public Gun(String name, MaterialStorage id) {
        super(name, id, name, null, true);
    }

    @SuppressWarnings("deprecation")
    public static boolean USE_THIS_INSTEAD_OF_INDEVIDUAL_SHOOT_METHODS(Gun g, Player player, double acc, boolean holdingRMB) {
        boolean offhand = QualityArmory.isIronSights(player.getInventory().getItemInHand());
        if ((!offhand && getAmount(player) > 0)
                || (offhand && Update19OffhandChecker.hasAmountOFfhandGreaterthan(player, 0))) {
            QAWeaponPrepareShootEvent shootevent = new QAWeaponPrepareShootEvent(player, g);
            Bukkit.getPluginManager().callEvent(shootevent);
            if (shootevent.isCancelled())
                return false;
            GunUtil.basicShoot(offhand, g, player, acc, holdingRMB);
            return true;
        }
        return false;
    }

    public static int getAmount(Player player) {
        return getAmount(player.getInventory().getItemInHand());
    }

    public static int getAmount(ItemStack is) {
        if (is.getType().equals(Material.AIR)) return 0;

        return NBTHook.getInt(is, "ammo");
    }

    public static void updateAmmo(Gun g, ItemStack current, int amount) {
        NBTHook.setInt(current, "ammo", amount);
        Gun.updateAmmoLore(g, current, amount);
    }

    public static void updateAmmoLore(Gun g, ItemStack current, int amount) {
        if (QAMain.getConfiguration().features.enableLoreGunBullets && g != null) {
            ItemMeta meta = current.getItemMeta();
            if (meta == null || !meta.hasLore()) return;

            List<String> lore = meta.getLore();
            if (lore == null) return;

            for (int i = 0; i < lore.size(); i++) {
                String loreLine = lore.get(i);
                if (loreLine.startsWith(QAMain.getMessages().lore.bullets)) {
                    lore.set(i, QAMain.getMessages().lore.bullets + ": " + (amount) + "/" + g.getMaxBullets());
                    break;
                }
            }

            meta.setLore(lore);
            current.setItemMeta(meta);
        }
    }

    public static void updateAmmo(Gun g, Player player, int amount) {
        ItemStack current = player.getInventory().getItemInHand();

        if (g == null) g = QualityArmory.getGun(current);
        updateAmmo(g, current, amount);

        if (QAMain.getConfiguration().ui.showAmmoInXpBar)
            GunUtil.updateXPBar(player, g, amount);
    }

    public static List<String> getGunLore(Gun g, ItemStack current, int amount) {
        List<String> lore = (current != null && current.hasItemMeta() && current.getItemMeta().hasLore()) ? current.getItemMeta().getLore() : new ArrayList<>();
        OLD_ItemFact.addVariantData(null, lore, g);
        if (QAMain.getConfiguration().features.enableLoreGunInfoMessages) {
            if (QAMain.getConfiguration().features.enableLoreGunBullets) lore.add(QAMain.getMessages().lore.bullets + ": " + amount + "/" + g.getMaxBullets());
            lore.add(QAMain.getMessages().lore.damage + ": " + StatModifier.format(g.getDamage()));
            lore.add(QAMain.getMessages().lore.dps + ": "
                    + (g.isAutomatic()
                    ? StatModifier.format(2 * g.getFireRate() * g.getDamage())
                    + (g.getBulletsPerShot() > 1 ? "x" + g.getBulletsPerShot() : "")
                    : StatModifier.format((int) (1.0 / g.getDelayBetweenShotsInSeconds()) * g.getDamage())
                    + (g.getBulletsPerShot() > 1 ? "x" + g.getBulletsPerShot() : "")));
            if (g.getAmmoType() != null)
                lore.add(QAMain.getMessages().lore.ammo + ": " + g.getAmmoType().getDisplayName());
        }
        for (GunPart part : g.getParts())
            part.describe(g, lore);
        if (QAMain.getConfiguration().resourcepack.autoDetectVersion && Bukkit.getPluginManager().isPluginEnabled("ViaRewind")) {
            if (g.is18Support()) {
                lore.add(QAMain.getMessages().lore.legacyWeapon);
            }
        }

        if (QAMain.getConfiguration().weapons.durability)
            if (current == null) {
                lore = setDurabilityDamage(g, lore, g.getDurability());
            } else {
                lore = setDurabilityDamage(g, lore, getDamage(current));
            }
        if (QAMain.getConfiguration().features.enableLoreControlHelpMessages) {
            if (g.isAutomatic()) {
                lore.add(QAMain.getMessages().lore.controls.singleFire);
                lore.add(QAMain.getMessages().lore.controls.fullAuto);
                lore.add(QAMain.getMessages().lore.controls.reload);
            } else {
                lore.add(QAMain.getMessages().lore.controls.singleFire);
                lore.add(QAMain.getConfiguration().weapons.ironsights.rightClick ? QAMain.getMessages().lore.controls.reloadDrop : QAMain.getMessages().lore.controls.reloadRightClick);
                if (g.hasIronSights())
                    lore.add(QAMain.getConfiguration().weapons.ironsights.rightClick ? QAMain.getMessages().lore.controls.ironsightsRightClick : QAMain.getMessages().lore.controls.ironsightsSneak);
            }
            if (QAMain.getConfiguration().attachments.enabled && QAMain.getConfiguration().attachments.openWithRightClick && !g.getAttachmentSlots().isEmpty())
                lore.add(QAMain.getMessages().lore.controls.customize);
        }

        if (current != null && current.hasItemMeta() && current.getItemMeta().hasLore())
            for (String s : current.getItemMeta().getLore()) {
                if (ChatColor.stripColor(s).contains("UUID")) {
                    lore.add(s);
                    break;
                }
            }
        return lore;
    }

    /**
     * @return Whether the gun item is reloading. Items without the NBT flag fall back to the reloading suffix
     * in their name.
     */
    public static boolean isReloading(ItemStack is) {
        Boolean tagged = ItemState.isReloading(is);
        if (tagged != null) return tagged;
        return is != null && is.hasItemMeta() && is.getItemMeta().hasDisplayName()
                && is.getItemMeta().getDisplayName().contains(QAMain.getMessages().weapon.reloading);
    }

    /**
     * @return The remaining durability, from NBT or, for older items, the durability lore line. -1 if unknown.
     */
    public static int getDamage(ItemStack is) {
        Integer tagged = ItemState.getDurability(is);
        if (tagged != null) return tagged;
        if (is != null && is.hasItemMeta() && is.getItemMeta().hasLore())
            for (String lore : is.getItemMeta().getLore()) {
                if (ChatColor.stripColor(lore).startsWith(ChatColor.stripColor(QAMain.getMessages().lore.durability))) {
                    return Integer.parseInt(lore.split(":")[1].split("/")[0].trim());
                }
            }
        return -1;
    }

    public static ItemStack durabilityDamage(Gun g, ItemStack is) {
        return setDurabilityDamage(g, is, getDamage(is) - 1);
    }

    public static ItemStack setDurabilityDamage(Gun g, ItemStack is, int damage) {
        ItemMeta im = is.getItemMeta();
        im.setLore(setDurabilityDamage(g, im.getLore(), damage));
        is.setItemMeta(im);
        ItemState.setDurability(is, damage);
        return is;
    }

    public static List<String> setDurabilityDamage(Gun g, List<String> lore, int damage) {
        boolean foundLine = false;
        double k = ((double) damage) / g.getDurability();
        ChatColor c = k > 0.5 ? ChatColor.DARK_GREEN : k > 0.25 ? ChatColor.GOLD : ChatColor.DARK_RED;
        for (int j = 0; j < lore.size(); j++) {
            if (ChatColor.stripColor(lore.get(j)).contains(ChatColor.stripColor(QAMain.getMessages().lore.durability))) {
                lore.set(j, c + QAMain.getMessages().lore.durability + ":" + damage + "/" + g.getDurability());
                foundLine = true;
                break;
            }
        }
        if (!foundLine) {
            lore.add(c + QAMain.getMessages().lore.durability + ":" + damage + "/" + g.getDurability());
        }
        return lore;
    }

    public static int getCalculatedExtraDurib(ItemStack is) {
        if (CustomItemManager.isUsingCustomData())
            return -1;
        if (!is.hasItemMeta() || !is.getItemMeta().hasLore() || is.getItemMeta().getLore().isEmpty())
            return -1;
        List<String> lore = is.getItemMeta().getLore();
        for (int i = 0; i < lore.size(); i++) {
            if (lore.get(i).startsWith(CALCTEXT))
                return Integer.parseInt(lore.get(i).split(CALCTEXT)[1]);
        }
        return -1;
    }

    public static ItemStack addCalulatedExtraDurib(ItemStack is, int number) {
        if (CustomItemManager.isUsingCustomData())
            return is;
        ItemMeta im = is.getItemMeta();
        List<String> lore = im.getLore();
        if (lore == null) {
            lore = new ArrayList<>();
        } else {
            if (getCalculatedExtraDurib(is) != -1)
                is = removeCalculatedExtra(is);
        }
        lore.add(CALCTEXT + number);
        im.setLore(lore);
        is.setItemMeta(im);
        return is;
    }

    public static ItemStack decrementCalculatedExtra(ItemStack is) {
        if (CustomItemManager.isUsingCustomData())
            return is;
        ItemMeta im = is.getItemMeta();
        List<String> lore = is.getItemMeta().getLore();
        for (int i = 0; i < lore.size(); i++) {
            if (lore.get(i).startsWith(CALCTEXT)) {
                lore.set(i, CALCTEXT + "" + (Integer.parseInt(lore.get(i).split(CALCTEXT)[1]) - 1));
            }
        }
        im.setLore(lore);
        is.setItemMeta(im);
        return is;
    }

    public static ItemStack removeCalculatedExtra(ItemStack is) {
        if (is.hasItemMeta() && is.getItemMeta().hasLore()) {
            ItemMeta im = is.getItemMeta();
            List<String> lore = is.getItemMeta().getLore();
            for (int i = 0; i < lore.size(); i++) {
                if (lore.get(i).startsWith(CALCTEXT)) {
                    lore.remove(i);
                }
            }
            im.setLore(lore);
            is.setItemMeta(im);
        }
        return is;
    }

    /**
     * Builds the gun of an item that is customized with a loadout. Every item with the same loadout gets the same
     * gun, which has the stats of its parts already applied and can be used anywhere the gun type can.
     *
     * @return The customized gun, or the gun type if the loadout is empty.
     */
    public Gun assemble(GunLoadout loadout) {
        if (baseType != this) return baseType.assemble(loadout);
        if (loadout.isEmpty()) return this;
        Gun known = assembled.get(loadout);
        if (known != null) return known;

        Gun gun = new Gun(getName(), getItemData());
        gun.baseType = this;
        gun.loadout = loadout;
        gun.parts = Collections.unmodifiableList(loadout.resolve(this));
        Gun source = this;
        for (GunPart part : gun.parts)
            source = part.replaceType(source);
        gun.copyFrom(source);
        gun.setDisplayname(source.getDisplayName());
        // Shared, so the fire delay can't be skipped by swapping between copies of a gun
        gun.lastshot = lastshot;
        gun.lastRMB = lastRMB;

        List<StatModifier> modifiers = new ArrayList<>();
        for (GunPart part : gun.parts)
            modifiers.addAll(part.getModifiers());
        StatModifier.applyAll(gun, modifiers);
        for (GunPart part : gun.parts)
            part.apply(gun);

        if (assembled.size() >= MAX_ASSEMBLED) assembled.clear();
        Gun raced = assembled.putIfAbsent(loadout, gun);
        return raced != null ? raced : gun;
    }

    /**
     * Assembles the guns with these loadouts again the next time they are used, because their parts changed.
     */
    public void forgetAssembled(Predicate<GunLoadout> loadouts) {
        baseType.assembled.keySet().removeIf(loadouts);
    }

    /**
     * @return The gun type, without the parts of the item this gun belongs to.
     */
    public Gun getBaseType() {
        return baseType;
    }

    public GunLoadout getLoadout() {
        return loadout;
    }

    /**
     * @return The attachments and other parts that customize this gun.
     */
    public List<GunPart> getParts() {
        return parts;
    }

    /**
     * Shows something on the model of the gun (1.21.4+).
     *
     * @param index where the resourcepack looks for it, unique for each kind of part.
     */
    public void setModelPart(int index, String model) {
        modelParts.put(index, model);
    }

    /**
     * @return The parts drawn on the gun by index, empty where there is nothing.
     */
    public List<String> getModelParts() {
        List<String> models = new ArrayList<>();
        for (Map.Entry<Integer, String> part : modelParts.entrySet()) {
            while (models.size() <= part.getKey()) models.add("");
            models.set(part.getKey(), part.getValue());
        }
        return models;
    }

    /**
     * @return Where attachments can be mounted: the slots set for this gun, or those of its weapon type.
     */
    public Set<AttachmentSlot> getAttachmentSlots() {
        if (attachmentSlots == null)
            attachmentSlots = AttachmentSlot.withCosmetics(AttachmentSlot.getDefaults(type));
        return attachmentSlots;
    }

    public void setAttachmentSlots(Collection<AttachmentSlot> slots) {
        this.attachmentSlots = slots == null ? null : AttachmentSlot.withCosmetics(slots);
    }

    /**
     * @return How the bullets fly. Not used by guns with custom projectiles.
     */
    public Ballistics getBallistics() {
        return ballistics;
    }

    public void setBallistics(Ballistics ballistics) {
        this.ballistics = ballistics;
    }

    public RecoilPattern getRecoilPattern() {
        return recoilPattern;
    }

    public void setRecoilPattern(RecoilPattern recoilPattern) {
        this.recoilPattern = recoilPattern;
    }

    /**
     * @return How the gun gets hot, or null if it doesn't.
     */
    public Overheating getOverheating() {
        return overheating;
    }

    public void setOverheating(Overheating overheating) {
        this.overheating = overheating;
    }

    /**
     * @return How much more often than others this gun jams, when jamming is enabled.
     */
    public double getJamMultiplier() {
        return jamMultiplier;
    }

    public void setJamMultiplier(double jamMultiplier) {
        this.jamMultiplier = jamMultiplier;
    }

    /**
     * @return The modes players can switch between.
     */
    public List<FireMode> getFireModes() {
        if (baseType != this) return baseType.getFireModes();
        if (fireModes != null) return fireModes;
        List<FireMode> modes = new ArrayList<>();
        modes.add(FireMode.of(this));
        if (!modes.contains(FireMode.SEMI))
            modes.add(FireMode.SEMI);
        if (QAMain.getConfiguration().weapons.fireModes.safety)
            modes.add(FireMode.SAFE);
        return modes;
    }

    public void setFireModes(List<FireMode> fireModes) {
        this.fireModes = fireModes;
    }

    public FireMode getFireMode() {
        return fireMode != null ? fireMode : FireMode.of(this);
    }

    /**
     * Only marks the gun. {@link FireMode#apply} also changes how it fires.
     */
    public void setFireMode(FireMode fireMode) {
        this.fireMode = fireMode;
    }

    /**
     * @return How many shots a burst has.
     */
    public int getBurstSize() {
        return burstSize > 0 ? burstSize : Math.max(getBulletsPerShot(), 1);
    }

    public void setBurstSize(int burstSize) {
        this.burstSize = burstSize;
    }

    /**
     * Copies everything but the name, model and state of another gun.
     */
    public void copyFrom(Gun g) {
        this.setIngredientsRaw(g.getIngredientsRaw());
        this.type = g.type;
        this.hasIronSights = g.hasIronSights;
        this.zoomLevel = g.zoomLevel;
        this.ammotype = g.ammotype;
        this.acc = g.acc;
        this.swaymultiplier = g.swaymultiplier;
        this.maxbull = g.maxbull;
        this.damage = g.damage;
        this.durib = g.durib;
        this.repairItem = g.repairItem;
        this.repairAmount = g.repairAmount;
        this.isAutomatic = g.isAutomatic;
        this.supports18 = g.supports18;
        this.nightVisionOnScope = g.nightVisionOnScope;
        this.headshotMultiplier = g.headshotMultiplier;
        this.isPrimaryWeapon = g.isPrimaryWeapon;
        this.explosionRadius = g.explosionRadius;
        this.explosionKnockback = g.explosionKnockback;
        this.setCustomLore(g.getCustomLore());
        this.weaponSounds = g.weaponSounds;
        this.setPrice(g.getPrice());
        this.setEnableShop(g.isEnableShop());
        this.delayBetweenShots = g.delayBetweenShots;
        this.switchDelay = g.switchDelay;
        this.shotsPerBullet = g.shotsPerBullet;
        this.firerate = g.firerate;
        this.ch = g.ch;
        this.rh = g.rh;
        this.maxDistance = g.maxDistance;
        this.particle = g.particle;
        this.particle_r = g.particle_r;
        this.particle_g = g.particle_g;
        this.particle_b = g.particle_b;
        this.particle_material = g.particle_material;
        this.particle_data = g.particle_data;
        this.lightl = g.lightl;
        this.enableMuzzleSmoke = g.enableMuzzleSmoke;
        this.glowEffect = g.glowEffect;
        this.unlimitedAmmo = g.unlimitedAmmo;
        this.customProjectile = g.customProjectile;
        this.velocity = g.velocity;
        this.recoil = g.recoil;
        this.swayUnscopedMultiplier = g.swayUnscopedMultiplier;
        this.useOffhandOverride = g.useOffhandOverride;
        this.volume = g.volume;
        this.reloadTime = g.reloadTime;
        this.enableSwayMovementModifier = g.enableSwayMovementModifier;
        this.enableSwaySneakModifier = g.enableSwaySneakModifier;
        this.enableSwayRunModifier = g.enableSwayRunModifier;
        this.knockbackPower = g.knockbackPower;
        this.slownessPower = g.slownessPower;
        this.breakableMaterials.clear();
        this.breakableMaterials.addAll(g.breakableMaterials);
        this.reloadingSound = g.reloadingSound;
        this.chargingSound = g.chargingSound;
        this.killedByMessage = g.killedByMessage;
        this.attachmentSlots = g.attachmentSlots;
        this.ballistics = g.ballistics;
        this.recoilPattern = g.recoilPattern;
        this.overheating = g.overheating;
        this.jamMultiplier = g.jamMultiplier;
        this.fireModes = g.fireModes;
        this.fireMode = g.fireMode;
        this.burstSize = g.burstSize;
        this.setEnableCrafting(g.isEnableCrafting());
        this.setMaxItemStack(g.getMaxItemStack());
    }

    public void setHasIronsights(boolean b) {
        this.hasIronSights = b;
    }

    public void setDuribility(int durib) {
        this.durib = durib;
    }

    /**
     * @return the item name (vanilla material or QualityArmory custom item) used to repair this gun,
     * or null to use the global default
     */
    public String getRepairItem() {
        return repairItem;
    }

    public void setRepairItem(String repairItem) {
        this.repairItem = repairItem;
    }

    /**
     * @return the durability restored by each repair item, or -1 to use the global default
     */
    public int getRepairAmount() {
        return repairAmount;
    }

    public void setRepairAmount(int repairAmount) {
        this.repairAmount = repairAmount;
    }
  
    /**
     * @return the delay in seconds before this gun can shoot after switching to it,
     * or a negative value to use the global weaponSwitchDelay
     */
    public double getSwitchDelay() {
        return switchDelay;
    }

    public void setSwitchDelay(double switchDelay) {
        this.switchDelay = switchDelay;
    }

    public void setSwayMultiplier(double multiplier) {
        this.swaymultiplier = multiplier;
    }

    public double getHeadshotMultiplier() {
        return headshotMultiplier;
    }

    public void setHeadshotMultiplier(double dam) {
        headshotMultiplier = dam;
    }

    public ChatColor getGlow() {
        return glowEffect;
    }

    /**
     * Sets the glow for the item. Null to disable the glow.
     */
    public void setGlow(ChatColor glow) {
        this.glowEffect = glow;
    }

    public int getLightOnShoot() {
        return lightl;
    }

    public void setLightOnShoot(int level) {
        lightl = level;
    }

    public double getRecoil() {
        return recoil;
    }

    public void setRecoil(double d) {
        this.recoil = d;
    }

    public void enableBetterAimingAnimations(boolean b) {
        useOffhandOverride = b;
    }

    public boolean hasBetterAimingAnimations() {
        return useOffhandOverride;
    }

    public double getVolume() {
        return volume;
    }

    public void setVolume(double f) {
        this.volume = f;
    }

    public double getReloadTime() {
        return reloadTime;
    }

    public void setReloadingTimeInSeconds(double time) {
        this.reloadTime = time;
    }

    public void setNightVision(boolean nightVisionOnScope) {
        this.nightVisionOnScope = nightVisionOnScope;
    }

    public void setAmmo(Ammo ammo) {
        this.ammotype = ammo;
    }

    public boolean hasnightVision() {
        return nightVisionOnScope;
    }

    public boolean usesCustomProjctiles() {
        return customProjectile != null;
    }

    public RealtimeCalculationProjectile getCustomProjectile() {
        return customProjectile;
    }

    public void setCustomProjectile(String key) {
        this.customProjectile = ProjectileManager.getHandler(key);
    }

    public void setRealtimeVelocity(double velocity) {
        this.velocity = velocity;
    }

    public double getVelocityForRealtimeCalculations() {
        return velocity;
    }

    public double getExplosionRadius() {
        return explosionRadius;
    }

    public void setExplosionRadius(double d) {
        this.explosionRadius = d;
    }

    public double getExplosionKnockback() {
        return explosionKnockback;
    }

    public void setExplosionKnockback(double d) {
        this.explosionKnockback = d;
    }

    public int getBulletsPerShot() {
        return shotsPerBullet;
    }

    public void setBulletsPerShot(int i) {
        this.shotsPerBullet = i;
    }

    public void setZoomLevel(int zoom) {
        this.zoomLevel = zoom;
    }

    public int getZoomWhenIronSights() {
        return zoomLevel;
    }

    public int getFireRate() {
        return firerate;
    }

    public void setFireRate(int firerate) {
        this.firerate = firerate;
    }

    public WeaponType getWeaponType() {
        return type;
    }

    public void setWeaponType(WeaponType type) {
        this.type = type;
    }

    public boolean isPrimaryWeapon() {
        return isPrimaryWeapon;
    }

    public void setIsPrimary(boolean isPrimary) {
        this.isPrimaryWeapon = isPrimary;
    }

    public boolean isAutomatic() {
        return isAutomatic;
    }

    public void setAutomatic(boolean automatic) {
        this.isAutomatic = automatic;
    }

    public void setUnlimitedAmmo(boolean b) {
        this.unlimitedAmmo = b;
    }

    public boolean shoot(Player player) {
        return shoot(player, false);
    }

    public boolean shoot(Player player, boolean holdingRMB) {
        return Gun.USE_THIS_INSTEAD_OF_INDEVIDUAL_SHOOT_METHODS(this, player, getSway(), holdingRMB);
    }

    public void setDeathMessage(String deathMessage) {
        this.killedByMessage = deathMessage;
    }

    public String getDeathMessage() {
        return killedByMessage != null ? killedByMessage : QAMain.getMessages().weapon.deathMessage;
    }

    public int getMaxBullets() {
        return maxbull;
    }

    public void setMaxBullets(int amount) {
        this.maxbull = amount;
    }

    public boolean playerHasAmmo(Player player) {
        if (player.getGameMode() == GameMode.CREATIVE)
            return true;
        if (hasUnlimitedAmmo())
            return true;
        if (getAmmoType() == null)
            return true;
        return GunUtil.hasAmmo(player, this);
    }

    public void setSound(WeaponSounds sound) {
        setSound(sound.getSoundName());
    }

    public void setSound(String sound) {
        this.weaponSounds.clear();
        this.weaponSounds.add(sound);
    }

    public void setSounds(List<String> sound) {
        this.weaponSounds = sound;
    }

    public void reload(Player player) {
        if (getChargingHandler() == null || (getReloadingingHandler() == null || !getReloadingingHandler().isReloading(player)))
            GunUtil.basicReload(this, player, hasUnlimitedAmmo(), reloadTime);
    }

    public double getDamage() {
        return damage;
    }


    public void setDurabilityDamage(float damage) {
        this.damage = damage;
    }

    public int getDurability() {
        return this.durib;
    }


    public void setSwayUnscopedMultiplier(double swaymultiplier) {
        this.swayUnscopedMultiplier = swaymultiplier;
    }

    public double getSwayUnscopedMultiplier() {
        return swayUnscopedMultiplier;
    }

    public Ammo getAmmoType() {
        return ammotype;
    }

    public boolean hasIronSights() {
        return hasIronSights;
    }

    public boolean hasUnlimitedAmmo() {
        if (unlimitedAmmo)
            return true;
        return ammotype == null;
    }

    public double getSway() {
        return acc;
    }

    public void setSway(double sway) {
        this.acc = sway;
    }

    public double getMovementMultiplier() {
        return swaymultiplier;
    }

    @Deprecated
    public String getWeaponSound() {
        return weaponSounds.get(0);
    }

    public List<String> getWeaponSounds() {
        return weaponSounds;
    }

    public double getDelayBetweenShotsInSeconds() {
        return delayBetweenShots;
    }

    public void setDelayBetweenShots(double seconds) {
        this.delayBetweenShots = seconds;
    }

    public HashMap<UUID, Long> getLastShotForGun() {
        return lastshot;
    }

    public ChargingHandler getChargingHandler() {
        return ch;
    }

    public void setChargingHandler(ChargingHandler ch) {
        this.ch = ch;
    }

    public ReloadingHandler getReloadingingHandler() {
        return rh;
    }

    public void setReloadingHandler(ReloadingHandler rh) {
        this.rh = rh;
    }

    public int getMaxDistance() {
        return maxDistance;
    }

    public void setMaxDistance(int a) {
        this.maxDistance = a;
    }

    @Override
    public boolean is18Support() {
        return supports18;
    }

    @Override
    public void set18Supported(boolean b) {
        supports18 = b;
    }

    public Particle getParticle() {
        return particle;
    }

    public double getParticleR() {
        return particle_r;
    }

    public double getParticleG() {
        return particle_g;
    }

    public double getParticleB() {
        return particle_b;
    }

    public int getParticleData() {
        return particle_data;
    }

    public Material getParticleMaterial() {
        return this.particle_material;
    }

    public void setParticles(Particle p) {
        this.setParticles(p, 1, 1, 1, Material.COAL_BLOCK);
    }

    public void setParticles(Particle p, int data) {
        this.setParticles(p, 1, 1, 1, Material.COAL_BLOCK, data);
    }

    public void setParticles(Particle p, double r, double g, double b, Material m) {
        setParticles(p, r, g, b, m, 0);
    }

    public void setParticles(Particle p, double r, double g, double b, Material m, int data) {
        particle = p;
        this.particle_data = data;
        this.particle_r = r;
        this.particle_g = g;
        this.particle_b = b;
        this.particle_material = m;
    }

    public boolean useMuzzleSmoke() {
        return enableMuzzleSmoke;
    }

    public void setUseMuzzleSmoke(boolean b) {
        this.enableMuzzleSmoke = b;
    }

    @Override
    public int compareTo(Gun arg0) {
        if (QAMain.getConfiguration().menu.orderShopByPrice) {
            return Double.compare(this.getPrice(), arg0.getPrice());
        }
        return this.getDisplayName().compareTo(arg0.getDisplayName());
    }

    @Override
    public boolean onRMB(Player e, ItemStack usedItem) {
        return onClick(e, usedItem, (QAMain.getConfiguration().weapons.controls.reloadOnlyOnOffhandSwap || QAMain.getConfiguration().features.swapReloadAndShootingControls));
    }

    @Override
    public boolean onShift(Player shooter, ItemStack usedItem, boolean toggle) {
        return false;
    }

    @Override
    public boolean onLMB(Player e, ItemStack usedItem) {
        return onClick(e, usedItem, !QAMain.getConfiguration().features.swapReloadAndShootingControls);
    }

    @Override
    public boolean handlesEquipSound() {
        return true;
    }

    @Override
    public boolean onSwapTo(Player shooter, ItemStack usedItem) {
        if (getSoundOnEquip() != null)
            shooter.getWorld().playSound(shooter.getLocation(), getSoundOnEquip(), getSoundOnEquipVolume(), 1);
        if (getSlownessPower() > 0) {
            if (shooter.hasPotionEffect(XPotion.SLOWNESS.getPotionEffectType()))
                if (shooter.getPotionEffect(XPotion.SLOWNESS.getPotionEffectType()).getAmplifier() != getSlownessPower())
                    shooter.removePotionEffect(XPotion.SLOWNESS.getPotionEffectType());
            shooter.addPotionEffect(new PotionEffect(XPotion.SLOWNESS.getPotionEffectType(), Integer.MAX_VALUE, getSlownessPower()));
        }
        return false;
    }

    @Override
    public boolean onSwapAway(Player shooter, ItemStack usedItem) {
        if (getSlownessPower() > 0) {
            if (shooter.hasPotionEffect(XPotion.SLOWNESS.getPotionEffectType()))
                if (shooter.getPotionEffect(XPotion.SLOWNESS.getPotionEffectType()).getAmplifier() == getSlownessPower())
                    shooter.removePotionEffect(XPotion.SLOWNESS.getPotionEffectType());
        }
        return false;
    }

    @Override
    public String getSoundOnEquip() {
        return null;
    }

    @Override
    public String getSoundOnHit() {
        return null;
    }

    @SuppressWarnings("deprecation")
    private boolean onClick(final Player player, ItemStack usedItem, boolean fire) {
        QAMain.DEBUG(() -> "CLICKED GUN " + getName());
        if (QAMain.getConfiguration().permissions.requireShoot && !player.getPlayer().hasPermission("qualityarmory.usegun")) {
            player.getPlayer().sendMessage(QAMain.getMessages().general.noPermission);
            return true;
        }
        if (QAMain.getConfiguration().permissions.perWeapon.shoot && !player.getPlayer().hasPermission("qualityarmory.usegun." + getName())) {
            player.getPlayer().sendMessage(QAMain.getMessages().general.noPermission);
            return true;
        }

        ItemStack offhandItem = Update19OffhandChecker.getItemStackOFfhand(player.getPlayer());
        boolean offhand = offhandItem != null && offhandItem.equals(usedItem);

        QAMain.DEBUG(() -> "Made it to gun/attachment check : " + getName());
        if (QAMain.getConfiguration().interactions.enableChestInteract) {
            Block b = player.getTargetBlock(null, 6);
            if (b != null && (b.getType() == Material.CHEST
                    || b.getType() == Material.TRAPPED_CHEST
                    || b.getType() == Material.ENDER_CHEST)) {
                QAMain.DEBUG("Chest interactable check has return true!");
                return true;
            }
        }

        if (fire) {
            QAMain.DEBUG("Fire mode called");
            if (isReloading(player.getPlayer().getItemInHand())) {
                if (!GunRefillerRunnable.hasItemReloaded(player, usedItem)) {
                    ItemStack tempused = usedItem;
                    ItemMeta im = tempused.getItemMeta();
                    im.setDisplayName(getDisplayName());
                    tempused.setItemMeta(im);
                    ItemState.setReloading(tempused, false);
                    if (offhand) {
                        Update19OffhandChecker.setOffhand(player.getPlayer(), tempused);
                        QAMain.DEBUG("odd. Reloading broke. Removing reloading message from offhand - firing");
                    } else {
                        player.getPlayer().setItemInHand(tempused);
                        QAMain.DEBUG("odd. Reloading broke. Removing reloading message from mainhand - firing");
                    }
                }
                QAMain.DEBUG("Reloading message 1!");
                return true;
            }
            if (!GunHandling.tryFire(player, this))
                return true;
            if (!isAutomatic() && QAMain.getPlayerState().getRapidFireTasks().containsKey(player.getPlayer().getUniqueId())) {
                QAMain.getPlayerState().getRapidFireTasks().remove(player.getPlayer().getUniqueId()).cancel();
                if (QAMain.getConfiguration().weapons.autoReloadWhenOutOfAmmo) {
                    if (getAmount(player) <= 0) {
                        if (offhand) {
                            player.getPlayer().setItemInHand(player.getPlayer().getInventory().getItemInOffHand());
                            player.getPlayer().getInventory().setItemInOffHand(null);
                            usedItem = player.getPlayer().getItemInHand();
                            offhand = false;
                        }
                        if (QAMain.getConfiguration().weapons.allowGunReload) {
                            QualityArmory.sendHotbarGunAmmoCount(player.getPlayer(), this, usedItem, ((getMaxBullets() != getAmount(player))
                                    && GunUtil.hasAmmo(player.getPlayer(), this)));
                            if ((getMaxBullets() != getAmount(player))) {
                                QAMain.DEBUG("Ammo full");
                            } else if (playerHasAmmo(player.getPlayer())) {
                                QAMain.DEBUG("Trying to reload WITH AUTORELOAD. player has ammo");
                                reload(player.getPlayer());
                            } else {
                                QAMain.DEBUG("Trying to reload WITH AUTORELOAD. player DOES NOT have ammo");
                            }
                        }
                        return true;
                    }
                }
            } else {
                QAMain.DEBUG("About to fire single shot");
                if (getAmount(player) <= 0) {
                    QAMain.DEBUG("Out of ammo");

                    if (QAMain.getPlayerState().getRapidFireTasks().containsKey(player.getUniqueId()))
                        QAMain.getPlayerState().getRapidFireTasks().remove(player.getUniqueId()).cancel();

                    if (Compat.WORLD_SOUND_BY_NAME)
                        player.getWorld().playSound(player.getLocation(), WeaponSounds.OUT_OF_AMMO_CLICK.getSoundName(), 1f, 1f);
                    else
                        player.playSound(player.getLocation(), WeaponSounds.OUT_OF_AMMO_CLICK.getSoundName(), 1f, 1f);

                    if (QAMain.getConfiguration().weapons.autoReloadWhenOutOfAmmo) {
                        if (offhand) {
                            IronsightsHandler.unAim(player);
                            usedItem = player.getPlayer().getItemInHand();
                            offhand = false;
                        }
                        if (QAMain.getConfiguration().weapons.allowGunReload) {
                            QualityArmory.sendHotbarGunAmmoCount(player.getPlayer(), this, usedItem,
                                    ((getMaxBullets() != getAmount(player))
                                            && GunUtil.hasAmmo(player.getPlayer(), this)));
                            if (playerHasAmmo(player.getPlayer())) {
                                QAMain.DEBUG("Trying to reload WITH AUTORELOAD. player has ammo");
                                reload(player.getPlayer());

                            } else {
                                QAMain.DEBUG("Trying to reload WITH AUTORELOAD. player DOES NOT have ammo");
                            }
                        }
                    }
                    return true;
                }
                if (!QAMain.getConfiguration().weapons.durability || getDamage(usedItem) > 0) {
                    boolean automaticfiring = true;
                    if (QAMain.getConfiguration().features.swapReloadAndShootingControls) {
                        if (lastRMB.containsKey(player.getUniqueId())) {
                            if (System.currentTimeMillis() - lastRMB.get(player.getUniqueId()) <= 600) {
                                automaticfiring = true;
                            }
                        }
                        lastRMB.put(player.getUniqueId(), System.currentTimeMillis());
                    }
                    if (!GunUtil.isDelay(this, player) && getKnockbackPower() != 0) {
                        Vector currentVelocity = player.getVelocity();
                        currentVelocity.add(player.getLocation().getDirection().normalize().multiply(-getKnockbackPower()));
                        player.setVelocity(currentVelocity);
                    }
                    QAMain.DEBUG("" + shoot(player.getPlayer(), automaticfiring));
                } else {
                    player.getPlayer().playSound(player.getPlayer().getLocation(), WeaponSounds.METALHIT.getSoundName(), 1, 1);
                    QAMain.DEBUG("Durablility less than 0");
                }
            }

            QualityArmory.sendHotbarGunAmmoCount(player.getPlayer(), this, usedItem, false);
            return true;

        } else {
            QAMain.DEBUG("Non-Fire mode activated");
            if (GunHandling.clearJam(player, this))
                return true;


            if (QAMain.getConfiguration().weapons.ironsights.rightClick
                    && Update19OffhandChecker.supportOffhand(player.getPlayer())) {
                if (hasIronSights()) {
                    if (Compat.OFFHAND) {

                        if (isReloading(player.getPlayer().getItemInHand())) {
                            if (!GunRefillerRunnable.hasItemReloaded(player, usedItem)) {
                                ItemStack tempused = usedItem.clone();
                                ItemMeta im = tempused.getItemMeta();
                                im.setDisplayName(getDisplayName());
                                tempused.setItemMeta(im);
                                ItemState.setReloading(tempused, false);
                                if (offhand) {
                                    Update19OffhandChecker.setOffhand(player.getPlayer(), tempused);
                                    QAMain.DEBUG(
                                            "odd. Reloading broke. Removing reloading message from offhand - reload");
                                } else {
                                    player.getPlayer().setItemInHand(tempused);
                                    QAMain.DEBUG(
                                            "odd. Reloading broke. Removing reloading message from mainhand - reload");
                                }
                            }
                            QAMain.DEBUG("Reloading message 1!");
                            return true;
                        }

                        IronsightsHandler.aim(player);

                        final Gun checkTo = QualityArmory
                                .getGun(Update19OffhandChecker.getItemStackOFfhand(player.getPlayer()));
                        new FoliaRunnable() {

                            @Override
                            public void run() {
                                if (!player.getPlayer().isOnline()) {
                                    QAMain.DEBUG("Canceling since player is offline");
                                    cancel();
                                    return;
                                }
                                Gun g = null;
                                if (!QualityArmory.isIronSights(player.getPlayer().getItemInHand())
                                        || (g = QualityArmory.getGun(
                                        Update19OffhandChecker.getItemStackOFfhand(player.getPlayer()))) == null
                                        || g != checkTo) {
                                    QAMain.toggleNightvision(player.getPlayer(), checkTo, false);
                                    QAMain.DEBUG(
                                            "Removing nightvision since either the main hand is not ironsights/ offhand gun is null. : "
                                                    + (!QualityArmory.isIronSights(player.getPlayer().getItemInHand()))
                                                    + " "
                                                    + ((g = QualityArmory.getGun(Update19OffhandChecker
                                                    .getItemStackOFfhand(player.getPlayer()))) == null)
                                                    + " " + (g != checkTo));
                                    cancel();
                                    return;
                                }

                            }
                        }.runTaskTimer(QAMain.getInstance(), player, 20, 20);


                        QualityArmory.sendHotbarGunAmmoCount(player.getPlayer(), this, usedItem, false);
                    } else {
                        Bukkit.broadcastMessage(QAMain.getMessages().general.prefix
                                + "Ironsights not compatible for versions lower than 1.8. The server owner should set EnableIronSights to false in the plugin's config");
                    }
                } else {
                }
                QAMain.DEBUG("Ironsights on RMB finished");
            } else {
                QAMain.DEBUG("Reload called");
                Block targetblock = player.getTargetBlock(null, 5);
                if (targetblock != null && QAMain.getBlockRules().isInteractable(targetblock.getType())) {
                    QAMain.DEBUG(() -> "Canceled interact because block is " + targetblock.getType().name());
                    return false;
                } else {
                    if (QAMain.getConfiguration().weapons.allowGunReload) {
                        QualityArmory.sendHotbarGunAmmoCount(player.getPlayer(), this, usedItem,
                                ((getMaxBullets() != getAmount(player))
                                        && GunUtil.hasAmmo(player.getPlayer(), this)));
                        if (playerHasAmmo(player.getPlayer())) {
                            QAMain.DEBUG("Trying to reload. player has ammo");
                            reload(player.getPlayer());
                        } else {
                            QAMain.DEBUG("Trying to reload. player DOES NOT have ammo");
                        }
                    } else {
                        QAMain.DEBUG("Reloading has been disabled");
                    }
                }
            }

        }
        QAMain.DEBUG("Reached end for gun-check!");
        return true;
    }

    public void damageDurability(Player player) {
        if (QAMain.getConfiguration().weapons.durability) {
            if (QualityArmory.isIronSights(player.getItemInHand())) {
                Update19OffhandChecker.setOffhand(player, durabilityDamage(this, Update19OffhandChecker.getItemStackOFfhand(player)));
            } else {
                player.setItemInHand(durabilityDamage(this, player.getItemInHand()));
            }
        }
    }

    @Override
    public ItemStack getItemStack() {
        return CustomItemManager.getItemType("gun").getItem(this.getItemData().getMat(), this.getItemData().getData(), this.getItemData().getVariant());
    }

    public boolean isEnableSwaySneakModifier() {
        return enableSwaySneakModifier;
    }

    public void setEnableSwaySneakModifier(boolean enableSwaySneakModifier) {
        this.enableSwaySneakModifier = enableSwaySneakModifier;
    }

    public boolean isEnableSwayMovementModifier() {
        return enableSwayMovementModifier;
    }

    public void setEnableSwayMovementModifier(boolean enableSwayMovementModifier) {
        this.enableSwayMovementModifier = enableSwayMovementModifier;
    }

    public boolean isEnableSwayRunModifier() {
        return enableSwayRunModifier;
    }

    public void setEnableSwayRunModifier(boolean enableSwayRunModifier) {
        this.enableSwayRunModifier = enableSwayRunModifier;
    }

    public void setKnockbackPower(double power) {
        this.knockbackPower = power;
    }

    public double getKnockbackPower() {
        return knockbackPower;
    }

    public long getLastTimeRMB(Player player) {
        if (!lastRMB.containsKey(player.getUniqueId()))
            return 0;
        return lastRMB.get(player.getUniqueId());
    }

    public void setSlownessPower(int power) {
        this.slownessPower = power;
    }

    public int getSlownessPower() {
        return slownessPower;
    }

    public String getReloadingSound() {
        return reloadingSound;
    }

    public void setReloadingSound(String reloadingSound) {
        this.reloadingSound = reloadingSound;
    }

    public String getChargingSound() {
        return chargingSound;
    }

    public void setChargingSound(String chargingSound) {
        this.chargingSound = chargingSound;
    }

    public List<Material> getBreakableMaterials() {
        return breakableMaterials;
    }

    @Override
    public String toString() {
        return "Gun{" +
                "glowEffect=" + glowEffect +
                ", unlimitedAmmo=" + unlimitedAmmo +
                ", lastshot=" + lastshot +
                ", supports18=" + supports18 +
                ", nightVisionOnScope=" + nightVisionOnScope +
                ", customProjectile=" + customProjectile +
                ", velocity=" + velocity +
                ", explosionRadius=" + explosionRadius +
                ", recoil=" + recoil +
                ", type=" + type +
                ", hasIronSights=" + hasIronSights +
                ", zoomLevel=" + zoomLevel +
                ", ammotype=" + ammotype +
                ", acc=" + acc +
                ", swaymultiplier=" + swaymultiplier +
                ", swayUnscopedMultiplier=" + swayUnscopedMultiplier +
                ", maxbull=" + maxbull +
                ", damage=" + damage +
                ", durib=" + durib +
                ", isAutomatic=" + isAutomatic +
                ", headshotMultiplier=" + headshotMultiplier +
                ", isPrimaryWeapon=" + isPrimaryWeapon +
                ", useOffhandOverride=" + useOffhandOverride +
                ", weaponSounds=" + weaponSounds +
                ", volume=" + volume +
                ", delayBetweenShots=" + delayBetweenShots +
                ", shotsPerBullet=" + shotsPerBullet +
                ", firerate=" + firerate +
                ", reloadTime=" + reloadTime +
                ", ch=" + ch +
                ", rh=" + rh +
                ", enableSwayMovementModifier=" + enableSwayMovementModifier +
                ", enableSwaySneakModifier=" + enableSwaySneakModifier +
                ", enableSwayRunModifier=" + enableSwayRunModifier +
                ", maxDistance=" + maxDistance +
                ", particle=" + particle +
                ", particle_data=" + particle_data +
                ", particle_r=" + particle_r +
                ", particle_g=" + particle_g +
                ", particle_b=" + particle_b +
                ", particle_material=" + particle_material +
                ", lightl=" + lightl +
                ", enableMuzzleSmoke=" + enableMuzzleSmoke +
                ", knockbackPower=" + knockbackPower +
                ", slownessPower=" + slownessPower +
                ", breakableMaterials=" + breakableMaterials +
                ", reloadingSound='" + reloadingSound + '\'' +
                ", chargingSound='" + chargingSound + '\'' +
                ", killedByMessage='" + killedByMessage + '\'' +
                ", lastRMB=" + lastRMB +
                '}';
    }
}
