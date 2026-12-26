package me.zombie_striker.qg;

import me.zombie_striker.customitemmanager.qa.ItemBridgePatch;
import me.zombie_striker.qg.api.IQualityArmoryAPI;
import me.zombie_striker.qg.api.QualityArmoryAPI;
import me.zombie_striker.qg.attachments.AttachmentTypes;
import me.zombie_striker.qg.commands.CommandRegistry;
import me.zombie_striker.qg.commands.Commands;
import me.zombie_striker.qg.cosmetics.NameTag;
import me.zombie_striker.qg.editor.ChatInput;
import me.zombie_striker.qg.editor.ItemEditor;
import me.zombie_striker.qg.editor.TestRange;
import me.zombie_striker.qg.guns.chargers.*;
import me.zombie_striker.qg.guns.handling.FireMode;
import me.zombie_striker.qg.guns.projectiles.*;
import me.zombie_striker.qg.guns.reloaders.*;
import me.zombie_striker.qg.handlers.*;
import me.zombie_striker.qg.hooks.MimicHookHandler;
import me.zombie_striker.qg.hooks.PlaceholderAPIHook;
import me.zombie_striker.qg.hooks.QuickShopHook;
import me.zombie_striker.qg.hooks.anticheat.AntiCheatHook;
import me.zombie_striker.qg.hooks.anticheat.MatrixHook;
import me.zombie_striker.qg.hooks.anticheat.VulcanHook;
import me.zombie_striker.qg.hooks.mythicmobs.MythicMobsHook;
import me.zombie_striker.qg.hooks.protection.ProtectionHandler;
import me.zombie_striker.qg.listener.*;
import me.zombie_striker.qg.miscitems.MiscItemManager;
import me.zombie_striker.qg.npcs.GunnerTrait;
import me.zombie_striker.qg.npcs_sentinel.SentinelQAHandler;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.ErrorReporter;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.ServicePriority;
import org.mcmonkey.sentinel.SentinelPlugin;

import java.util.logging.Level;

/**
 * The steps that run once when the plugin is enabled. What has to be loaded again on
 * {@code /qa reload} is in {@link QAMain#reloadVals()}.
 */
public class PluginLoader {
    private final QAMain plugin;
    private final PluginManager pluginManager;

    public PluginLoader(QAMain plugin) {
        this.plugin = plugin;
        this.pluginManager = plugin.getServer().getPluginManager();
    }

    /**
     * Registers what the item files refer to by name. Runs before the items are loaded.
     */
    public void registerHandlers() {
        ChargingManager.add(new BoltactionCharger());
        ChargingManager.add(new BreakactionCharger());
        ChargingManager.add(new PumpactionCharger());
        ChargingManager.add(new RevolverCharger());
        ChargingManager.add(new BurstFireCharger());
        ChargingManager.add(new DelayedBurstFireCharger());
        ChargingManager.add(new PushbackCharger());
        ChargingManager.add(new RequireAimCharger());

        ReloadingManager.add(new PumpactionReloader());
        ReloadingManager.add(new SingleBulletReloader());
        ReloadingManager.add(new SlideReloader());
        ReloadingManager.add(new M1GarandReloader());

        ProjectileManager.add(new MiniNukeProjectile());
        ProjectileManager.add(new ExplodingRoundProjectile());
        ProjectileManager.add(new HomingRocketProjectile());
        ProjectileManager.add(new RocketProjectile());
        ProjectileManager.add(new FireProjectile());

        MiscItemManager.registerDefaults();
        AttachmentTypes.registerDefaults();
        FireMode.registerResolver();
        NameTag.registerResolver();
        ItemEditor.registerResolver();
    }

    public void setupHooks() {
        ProtectionHandler.init();

        AntiCheatHook.registerHook("Matrix", MatrixHook.class);
        AntiCheatHook.registerHook("Vulcan", VulcanHook.class);

        if (pluginManager.isPluginEnabled("QuickShop")) {
            this.registerListener(new QuickShopHook());
            plugin.getLogger().info("Found QuickShop. Loaded support");
        }

        if (pluginManager.isPluginEnabled("PlaceholderAPI")) {
            new PlaceholderAPIHook(plugin).register();
            plugin.getLogger().info("Found PlaceholderAPI. Loaded support");
        }

        if (pluginManager.isPluginEnabled("Mimic")) {
            try {
                MimicHookHandler.register();
                plugin.getLogger().info("Found Mimic. Loaded support");
            } catch (RuntimeException | LinkageError e) {
                ErrorReporter.report("registering the Mimic hook", e);
            }
        }

        ParticleHandlers.initValues();
        if (pluginManager.getPlugin("ItemBridge") != null) {
            ItemBridgePatch.setup(plugin);
        }

        if (pluginManager.isPluginEnabled("Sentinel")) {
            try {
                SentinelPlugin.integrations.add(new SentinelQAHandler());
            } catch (RuntimeException | LinkageError e) {
                ErrorReporter.report("registering the Sentinel integration", e);
            }
        }

        if (pluginManager.getPlugin("MythicMobs") != null) {
            try {
                this.registerListener(new MythicMobsHook());
                plugin.getLogger().info("Found MythicMobs. Loaded support");
            } catch (RuntimeException | LinkageError e) {
                plugin.getLogger().log(Level.WARNING, "Failed to load the MythicMobs support. Only MythicMobs 5 is supported.", e);
            }
        }
    }

    /**
     * After a server reload the online players already have the resourcepack.
     */
    public void acceptOnlinePlayers() {
        new FoliaRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers())
                    QAMain.getResourcepacks().setAccepted(player.getUniqueId());
            }
        }.runTaskLater(plugin, 1);
    }

    public void registerTraits() {
        if (pluginManager.getPlugin("Citizens") == null) return;
        try {
            net.citizensnpcs.api.CitizensAPI.getTraitFactory()
                    .registerTrait(net.citizensnpcs.api.trait.TraitInfo.create(GunnerTrait.class));
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.WARNING, "Citizens 2.0 failed to register gunner trait (Ignore this.)", e);
        }
    }

    public void registerCommands() {
        CommandRegistry commands = Commands.create(plugin);
        PluginCommand command = plugin.getCommand("QualityArmory");
        if (command != null) {
            command.setExecutor(commands);
            command.setTabCompleter(commands);
        }
    }

    public void registerEvents() {
        this.registerListener(new WeaponUseListener(plugin));
        this.registerListener(new WeaponReloadListener(plugin));
        this.registerListener(new InventoryListener(plugin));
        this.registerListener(new AttachmentListener());
        this.registerListener(new ItemEditor());
        this.registerListener(new ChatInput());
        this.registerListener(new TestRange());
        this.registerListener(new ItemDropListener(plugin));
        this.registerListener(new BlockListener(plugin));
        this.registerListener(new PlayerDeathListener());
        this.registerListener(new PlayerConnectionListener(plugin));
        this.registerListener(new GunDamageHandler());
        this.registerListener(new AimManager(plugin));

        if (pluginManager.isPluginEnabled("ChestShop")) {
            try {
                this.registerListener(new ChestShopHandler());
            } catch (RuntimeException | LinkageError e) {
                ErrorReporter.report("registering the ChestShop hook", e);
            }
        }

        if (Compat.hasClass("org.bukkit.event.player.PlayerResourcePackStatusEvent")) {
            this.registerListener(new Update19resourcepackhandler(plugin));
        } else {
            plugin.getLogger().info(QAMain.getMessages().general.prefix + " Resourcepack handler has been disabled due to the update being used.");
        }

        // Off hand, anvil and swing events (1.9+)
        if (Compat.OFFHAND)
            this.registerListener(new Update19Events());
    }

    public void registerApi() {
        plugin.getServer().getServicesManager().register(IQualityArmoryAPI.class, new QualityArmoryAPI(), plugin, ServicePriority.Normal);
    }

    public void loadUpdater() {
        if (QAMain.getConfiguration().features.autoUpdate)
            new GithubUpdater(plugin, "Lorenzo0111", "QualityArmory", "QualityArmory.jar").checkAsync();
    }

    public void loadMetrics() {
        Metrics metrics = new Metrics(plugin, 1699);
        metrics.addCustomChart(new Metrics.SimplePie("GunCount", () -> QAMain.getItemRegistry().getGuns().size() + ""));
        metrics.addCustomChart(new Metrics.SimplePie("uses_default_resourcepack", () -> QAMain.getConfiguration().resourcepack.overrideDefault + ""));
        metrics.addCustomChart(new Metrics.SimplePie("has_an_expansion_pack", () -> !QAMain.getItemRegistry().getExpansionPacks().isEmpty() + ""));
    }

    public void startTasks() {
        if (UnbreakableItemsTask.isNeeded())
            new UnbreakableItemsTask(plugin).runTaskTimer(plugin, 20, 15);
        new HeldGunTask(plugin).runTaskTimer(plugin, 20, HeldGunTask.PERIOD);
    }

    private void registerListener(Listener listener) {
        pluginManager.registerEvents(listener, plugin);
    }
}
