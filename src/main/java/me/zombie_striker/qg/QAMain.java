package me.zombie_striker.qg;

import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.customitemmanager.AbstractItem;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.CustomItemManager;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.customitemmanager.qa.AbstractCustomGunItem;
import me.zombie_striker.qg.ammo.Ammo;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.armor.ArmorObject;
import me.zombie_striker.qg.boundingbox.BoundingBoxManager;
import me.zombie_striker.qg.commands.CommandRegistry;
import me.zombie_striker.qg.config.*;
import me.zombie_striker.qg.crafting.Crafting;
import me.zombie_striker.qg.editor.ItemEditor;
import me.zombie_striker.qg.gui.MenuManager;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.utils.GunRefillerRunnable;
import me.zombie_striker.qg.handlers.*;
import me.zombie_striker.qg.hooks.NBTHook;
import me.zombie_striker.qg.hooks.protection.ProtectionHandler;
import me.zombie_striker.qg.miscitems.ThrowableItemRegistry;
import me.zombie_striker.qg.npcs.Gunner;
import me.zombie_striker.qg.state.*;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.ErrorReporter;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Level;

public class QAMain extends JavaPlugin {


    /** @deprecated Use {@link #getItemRegistry()}. Kept for addons; it is the same map. */
    @Deprecated
    public static HashMap<MaterialStorage, Gun> gunRegister = new LinkedHashMap<>();
    /** @deprecated Use {@link #getItemRegistry()}. Kept for addons; it is the same map. */
    @Deprecated
    public static HashMap<MaterialStorage, Ammo> ammoRegister = new LinkedHashMap<>();
    /** @deprecated Use {@link #getItemRegistry()}. Kept for addons; it is the same map. */
    @Deprecated
    public static HashMap<MaterialStorage, CustomBaseObject> miscRegister = new LinkedHashMap<>();
    /** @deprecated Use {@link #getItemRegistry()}. Kept for addons; it is the same map. */
    @Deprecated
    public static HashMap<MaterialStorage, ArmorObject> armorRegister = new LinkedHashMap<>();
    /** @deprecated Use {@link #getItemRegistry()}. Kept for addons; it is the same list. */
    @Deprecated
    public static ArrayList<MaterialStorage> expansionPacks = new ArrayList<>();
    /** @deprecated Use {@link #getPlayerState()}. Kept for addons; it is the same map. */
    @Deprecated
    public static Map<UUID, List<GunRefillerRunnable>> reloadingTasks = new ConcurrentHashMap<>();

    private static QAMain main;

    private PluginLoader loader;
    private MainConfig mainConfig;
    private MessagesConfig messages;
    private MenuManager menuManager;
    private final ItemRegistry itemRegistry = new ItemRegistry();
    private final PlayerStateManager playerState = new PlayerStateManager();
    private final Integrations integrations = new Integrations();
    private final BlockRules blockRules = new BlockRules();
    private ResourcepackManager resourcepacks;
    private final List<Gunner> gunners = new ArrayList<>();
    private final List<Scoreboard> glowScoreboards = new ArrayList<>();

    public static QAMain getInstance() {
        return main;
    }

    public static MainConfig getConfiguration() {
        return getInstance().mainConfig;
    }

    public static MessagesConfig getMessages() {
        return getInstance().messages;
    }

    public static ItemRegistry getItemRegistry() {
        return getInstance().itemRegistry;
    }

    public static PlayerStateManager getPlayerState() {
        return getInstance().playerState;
    }

    public static ResourcepackManager getResourcepacks() {
        return getInstance().resourcepacks;
    }

    public static Integrations getIntegrations() {
        return getInstance().integrations;
    }

    public static BlockRules getBlockRules() {
        return getInstance().blockRules;
    }

    /**
     * @return Citizens gunner NPCs, disposed when the plugin is disabled.
     */
    public List<Gunner> getGunners() {
        return gunners;
    }

    /**
     * @return Scoreboards that have the glow color teams registered.
     */
    public List<Scoreboard> getGlowScoreboards() {
        return glowScoreboards;
    }

    private static final String GLOW_TEAM_PREFIX = "QA_";
    /** Item ids used by QualityArmory Vehicles. */
    private static final int[] VEHICLE_ITEM_IDS = {80, 81, 82, 83, 84, 85, 86, 87, 88, 89, 92, 94, 95, 96, 97, 104, 111, 112, 114, 115, 116};
    /** {@code LivingEntity#getPotionEffect} (1.11+). */
    private static final boolean GET_POTION_EFFECT = Compat.hasMethod("org.bukkit.entity.LivingEntity", "getPotionEffect", "org.bukkit.potion.PotionEffectType");

    public static boolean isVersionHigherThan(int mainVersion, int secondVersion) {
        return XReflection.supports(mainVersion, secondVersion, 0);
    }

    public static void toggleNightvision(Player player, Gun g, boolean add) {
        if (add) {
            if (g.getZoomWhenIronSights() > 0) {
                getPlayerState().getScoping().add(player.getUniqueId());
                player.addPotionEffect(new PotionEffect(XPotion.SLOWNESS.getPotionEffectType(), 1200, g.getZoomWhenIronSights()));
            }
            if (g.hasnightVision()) {
                getPlayerState().getScoping().add(player.getUniqueId());
                player.addPotionEffect(new PotionEffect(XPotion.NIGHT_VISION.getPotionEffectType(), 1200, 3));
            }
        } else {
            if (getPlayerState().getScoping().contains(player.getUniqueId())) {
                if (player.hasPotionEffect(XPotion.SLOWNESS.getPotionEffectType()) && (g == null || g.getZoomWhenIronSights() > 0))
                    player.removePotionEffect(XPotion.SLOWNESS.getPotionEffectType());
                boolean potionEff = false;
                if (GET_POTION_EFFECT) {
                    potionEff = player.hasPotionEffect(PotionEffectType.NIGHT_VISION)
                            && (g == null || g.hasnightVision())
                            && player.getPotionEffect(PotionEffectType.NIGHT_VISION).getAmplifier() == 3;
                } else {
                    for (PotionEffect pe : player.getActivePotionEffects())
                        if (pe.getType() == PotionEffectType.NIGHT_VISION)
                            potionEff = (g == null || g.hasnightVision()) && pe.getAmplifier() == 3;
                }
                if (potionEff)
                    player.removePotionEffect(PotionEffectType.NIGHT_VISION);
                getPlayerState().getScoping().remove(player.getUniqueId());
            }
        }

    }

    /** @return Whether debug messages are sent. Building them can be skipped otherwise. */
    public static boolean isDebugEnabled() {
        return getConfiguration().debug.enabled && getMessages() != null;
    }

    public static void DEBUG(String message) {
        if (isDebugEnabled())
            Bukkit.broadcast(getMessages().general.prefix + ChatColor.GREEN + " [DEBUG] " + ChatColor.RESET + message, "qualityarmory.debugmessages");
    }

    /**
     * Sends a debug message that is only built when debug is enabled. It must not have side effects.
     */
    public static void DEBUG(Supplier<String> message) {
        if (isDebugEnabled())
            DEBUG(message.get());
    }

    public static Scoreboard registerGlowTeams(Scoreboard sb) {
        if (sb.getTeam("QA_RED") == null) {
            for (ChatColor c : ChatColor.values()) {
                if (!c.isColor()) continue;

                String teamName = GLOW_TEAM_PREFIX + c.name();
                if (sb.getTeam(teamName) == null) {
                    Team team = sb.registerNewTeam(teamName);
                    team.setColor(c);
                }
            }
        }

        return sb;
    }

    public static void shopsSounds(Player player, boolean shop) {
        String sound = shop ? getConfiguration().menu.shopPurchaseSound : getConfiguration().menu.craftingSound;
        if (sound == null || sound.isEmpty() || sound.equalsIgnoreCase("none"))
            return;

        if (!sound.equalsIgnoreCase(MainConfig.Menu.DEFAULT_SOUND)) {
            player.playSound(player.getLocation(), sound, 0.7f, 1);
        } else if (shop) {
            XSound.BLOCK_ANVIL_USE.play(player, 0.7f, 1);
        } else {
            XSound.BLOCK_NOTE_BLOCK_HARP.play(player, 0.7f, 1);
        }
    }

    /** @deprecated Use {@link Crafting#hasIngredients(Player, CustomBaseObject)}. */
    @Deprecated
    public static boolean lookForIngre(Player player, CustomBaseObject a) {
        return Crafting.hasIngredients(player, a);
    }

    /** @deprecated Use {@link Crafting#hasIngredients(Player, Object[])}. */
    @Deprecated
    public static boolean lookForIngre(Player player, Object[] ings) {
        return Crafting.hasIngredients(player, ings);
    }

    /** @deprecated Use {@link Crafting#removeIngredients(Player, CustomBaseObject)}. */
    @Deprecated
    public static boolean removeForIngre(Player player, CustomBaseObject a) {
        return Crafting.removeIngredients(player, a);
    }

    /** @deprecated Use {@link Crafting#removeIngredients(Player, Object[])}. */
    @Deprecated
    public static boolean removeForIngre(Player player, Object[] ings) {
        return Crafting.removeIngredients(player, ings);
    }

    /** @deprecated Never found duplicates, so it does nothing. Kept for addons. */
    @Deprecated
    public static void checkforDups(Player p, ItemStack... curr) {
    }

    public static MaterialStorage m(int d) {
        return MaterialStorage.getMS(Material.DIAMOND_AXE, d, 0);
    }

    public static void openShopMenu(Player player) {
        MenuManager menus = getInstance().menuManager;
        if (menus != null) menus.openShopMenu(player);
    }

    public static void openCraftMenu(Player player) {
        MenuManager menus = getInstance().menuManager;
        if (menus != null) menus.openCraftMenu(player);
    }

    /** @deprecated Use {@link Crafting#registerIngredientNames(Map)}. */
    @Deprecated
    public static void registerCraftEntityNames(HashMap<MaterialStorage, ?> regMaps) {
        Crafting.registerIngredientNames(regMaps);
    }

    /** @deprecated Use {@link Crafting#findIngredientName(String, String)}. */
    @Deprecated
    public static String findCraftEntityName(String itemName, String defaultName) {
        return Crafting.findIngredientName(itemName, defaultName);
    }

    /**
     * GUNLIST:
     * <p>
     * 2: P30 3 PKP 4 MP5K 5 AK47 6: AK 7 M16 8 Remmington 9 FNFal 10 RPG 11 UMP 12
     * SW1911 13 M40 14 Ammo 556 15 9mm 16 buckshot 17 rocketRPG 18 Enfield 19 Henry
     * 20 MouserC96
     * <p>
     * 22 Grenades
     */

    @Override
    public void onDisable() {
        ItemEditor.closeAll();
        List<Entity> throwableEntities = new ArrayList<>(ThrowableItemRegistry.keySet());
        for (Entity entity : throwableEntities) {
            if (entity instanceof Item)
                entity.remove();
        }
        ThrowableItemRegistry.clear();

        for (Scoreboard s : glowScoreboards)
            for (Team t : new ArrayList<>(s.getTeams()))
                if (t.getName().startsWith(GLOW_TEAM_PREFIX))
                    t.unregister();

        for (Gunner g : gunners) {
            g.dispose();
        }

        playerState.shutdown();
        if (resourcepacks != null)
            resourcepacks.save();
    }

    @Override
    public void onEnable() {
        main = this;
        if (!this.getDataFolder().exists()) {
            this.getDataFolder().mkdirs();
        }
        this.resourcepacks = new ResourcepackManager(this.getDataFolder(), this.getLogger());
        gunRegister = itemRegistry.getGuns();
        ammoRegister = itemRegistry.getAmmo();
        miscRegister = itemRegistry.getMisc();
        armorRegister = itemRegistry.getArmor();
        expansionPacks = itemRegistry.getExpansionPacks();
        reloadingTasks = playerState.getReloadingTasks();
        this.mainConfig = new MainConfig();
        this.mainConfig.load();
        this.loadMessages();

        if (!NBTHook.init(this)) {
            getLogger().severe("NBT-API wasn't initialized properly, disabling the plugin");
            getLogger().severe("Check if a new QualityArmory version is available");
            getLogger().severe("If you don't want to wait, you can try installing the latest NBTAPI version from https://modrinth.com/plugin/nbtapi");
            getPluginLoader().disablePlugin(this);
            return;
        }

        this.loader = new PluginLoader(this);
        loader.registerHandlers();
        loader.setupHooks();

        this.reloadVals();

        loader.acceptOnlinePlayers();
        loader.registerTraits();
        loader.registerCommands();
        loader.registerEvents();
        loader.registerApi();
        loader.loadUpdater();
        loader.loadMetrics();
        loader.startTasks();
    }

    /**
     * Loads the configuration and every item file again.
     */
    public void reloadVals() {
        ErrorReporter.reset();
        this.mainConfig.load();
        ProtectionHandler.reload();
        itemRegistry.clearItems();
        this.loadMessages();
        resourcepacks.load();
        integrations.detect();

        if (Bukkit.getPluginManager().isPluginEnabled("WetSponge")) {
            getConfiguration().general.versionOverride = "1.8";
        }

        blockRules.reload(GunYMLLoader.getMaterials(this.mainConfig.world.destructableMaterials));

        this.loadItemType();
        this.loadItems();

        BulletWoundHandler.startTimer();
        this.loadGlow();

        if (menuManager != null) {
            menuManager.reload();
        } else {
            menuManager = new MenuManager(this);
        }

        BoundingBoxManager.initEntityTypeBoundingBoxes();
    }

    /**
     * Chooses how items are told apart: durability up to 1.13, custom model data since 1.14.
     */
    private void loadItemType() {
        String version = this.mainConfig.general.versionOverride;
        if (!version.equalsIgnoreCase("1.8") && !version.equalsIgnoreCase("1.13") && !version.equalsIgnoreCase("1.14"))
            version = !isVersionHigherThan(1, 9) ? "1.8" : !isVersionHigherThan(1, 14) ? "1.13" : "1.14";

        AbstractItem itemType;
        if (version.equals("1.8")) {
            itemType = new me.zombie_striker.customitemmanager.qa.versions.V1_8.CustomGunItem();
        } else if (version.equals("1.13")) {
            itemType = new me.zombie_striker.customitemmanager.qa.versions.V1_13.CustomGunItem();
            // Keep the item slots of QualityArmory Vehicles free
            if (!this.mainConfig.resourcepack.overrideDefault) {
                for (int id : VEHICLE_ITEM_IDS)
                    itemRegistry.addExpansionPack(MaterialStorage.getMS(Material.DIAMOND_AXE, id, 0));
            }
        } else {
            itemType = new me.zombie_striker.customitemmanager.qa.versions.V1_14.CustomGunItem()
                    .setOverrideAttackSpeed(this.mainConfig.items.overrideAttackSpeed);
        }
        CustomItemManager.registerItemType(getDataFolder(), "gun", itemType);
    }

    /**
     * Loads the item files again, without the rest of the configuration.
     */
    public void reloadItems() {
        itemRegistry.clearItems();
        this.loadItems();
        menuManager.reload();
    }

    private void loadItems() {
        // Rename old item keys first, so the default items below update the admin's values, not duplicates
        GunYMLLoader.migrateAll(getDataFolder());

        if (this.mainConfig.features.enableCreationOfDefaultFiles) {
            CustomItemManager.getItemType("gun").initItems(getDataFolder());
            DefaultFiles.create(this);
        }
        ((AbstractCustomGunItem) CustomItemManager.getItemType("gun")).initIronsights(getDataFolder());

        resourcepacks.applyDefaultPack(this.mainConfig);

        GunYMLLoader.loadAmmo(this);
        GunYMLLoader.loadMisc(this);
        GunYMLLoader.loadGuns(this);
        GunYMLLoader.loadAttachments(this);
        GunYMLLoader.loadArmor(this);

        Crafting.registerIngredientNames(itemRegistry.getGuns());
        Crafting.registerIngredientNames(itemRegistry.getAmmo());
        Crafting.registerIngredientNames(itemRegistry.getMisc());
        Crafting.registerIngredientNames(itemRegistry.getArmor());
        this.messages.saveIfChanged();
    }

    private void loadGlow() {
        if (!this.mainConfig.features.enableGlowEffects) return;
        glowScoreboards.clear();
        glowScoreboards.add(registerGlowTeams(Bukkit.getScoreboardManager().getMainScoreboard()));
    }

    public MenuManager getMenuManager() {
        return menuManager;
    }

    /**
     * @return The jar of the plugin.
     */
    public File getPluginFile() {
        return this.getFile();
    }

    private void loadMessages() {
        this.messages = new MessagesConfig(this.mainConfig.general.language);
        this.messages.load();
    }

    /** @deprecated Use {@link Crafting#parseItemIngredients(List)}. */
    @Deprecated
    public ItemStack[] convertIngredients(List<String> e) {
        return Crafting.parseItemIngredients(e);
    }

    /** @deprecated Use {@link Crafting#parseIngredients(List)}. */
    @Deprecated
    public Object[] convertIngredientsRaw(List<String> e) {
        return Crafting.parseIngredients(e);
    }

    /** @deprecated Use {@link Crafting#toIngredientString(Material, int, int)}. */
    @Deprecated
    public String getIngString(Material m, int durability, int amount) {
        return Crafting.toIngredientString(m, durability, amount);
    }

    /** @deprecated Use {@link CommandRegistry#sendHelp(CommandSender)}. */
    @Deprecated
    public void sendHelp(CommandSender sender) {
        CommandRegistry.sendHelp(sender);
    }

    /** @deprecated Never found duplicates: always returns false. Kept for addons. */
    @Deprecated
    public boolean isDuplicateGun(ItemStack is1, Player player) {
        return false;
    }

    public void handleException(Exception e) {
        if (this.mainConfig == null || this.mainConfig.debug.logExceptions)
            this.getLogger().log(Level.SEVERE, "An exception occurred in QualityArmory", e);
        else this.getLogger().severe("An exception occurred in QualityArmory. Enable 'log-exceptions' for more information: " + e.getMessage());
    }
}
