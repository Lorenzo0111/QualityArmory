package me.zombie_striker.qg.config;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.config.system.BaseConfiguration;
import me.zombie_striker.qg.config.system.Comment;
import me.zombie_striker.qg.config.system.Config;
import me.zombie_striker.qg.config.system.Section;
import me.zombie_striker.qg.utils.LocalUtils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Messages loaded from {@code lang/messages_<language>.yml}.
 * <p>
 * Every String is colorized when it is loaded, so the fields can be sent to players as they are.
 * Use {@link #format(String, Object...)} to replace {@code %placeholders%}.
 */
public class MessagesConfig extends BaseConfiguration {
    private static final String MATERIALS_PATH = "materials";

    public General general = new General();
    public Commands commands = new Commands();
    public Help help = new Help();
    public Shop shop = new Shop();
    public Crafting crafting = new Crafting();
    public Resourcepack resourcepack = new Resourcepack();
    public Lore lore = new Lore();
    public Weapon weapon = new Weapon();
    public Grenade grenade = new Grenade();
    public Medkit medkit = new Medkit();
    public Bleeding bleeding = new Bleeding();
    public AmmoBag ammoBag = new AmmoBag();

    public Stats stats = new Stats();
    public Attachments attachments = new Attachments();
    public FireModes fireModes = new FireModes();
    public Armor armor = new Armor();
    public Rarities rarities = new Rarities();
    public Editor editor = new Editor();

    private boolean dirty = false;

    @Section
    public static class General {
        @Config(oldPath = "Prefix")
        public String prefix = "&8[&2QualityArmory&8]&r";
        @Config(oldPath = "NoPerm")
        public String noPermission = "&c You do not have permission to do that.";
        @Config(oldPath = "Reload")
        public String reloaded = " Guns and configs have been reloaded.";
        @Config
        public String playerNotFound = " This player does not exist.";
        @Config
        public String playerNotOnline = "&c That player is not online";
        @Config
        public String consoleRequiresPlayer = " A player is required from the console. /QA give <item> <player> [amount]";
        @Config
        public String playerOnly = " This command can only be used by players.";
        @Comment("Name of the item shown in menus when an item can't be loaded")
        @Config
        public String itemLoadError = "&cError loading item";
    }

    @Section
    public static class Commands {
        @Config
        public String holdGunRequired = "&c You need to hold a gun to do this.";
        @Config
        public String holdAmmoTemplateRequired = " You need to hold an item that will be used as ammo.";
        @Config
        public String ammoCreated = " A new ammo type has been created.";
        @Config
        public String ammoCreatedReloadHint = " You will need to use /qa reload for the new ammo type to appear.";
        @Config
        public String itemNameRequired = " The item name is required";
        @Config
        public String validItems = " Valid items: ";
        @Comment("Placeholders: %item%")
        @Config
        public String itemNotFound = " Could not find item \"%item%\"";
        @Config
        public String locationRequired = " A valid location is required";
        @Comment("Placeholders: %item%")
        @Config
        public String droppingItem = " Dropping item %item% at that location";
        @Comment("Placeholders: %item%")
        @Config
        public String dropFailed = " Failed to drop item %item% at that location";
        @Comment("Placeholders: %item%")
        @Config
        public String givingItemSelf = " Adding %item% to your inventory";
        @Comment("Placeholders: %item%, %player%")
        @Config
        public String givingItemOther = " Adding %item% to %player%'s inventory";
        @Config
        public String resourcepackOverride = " Overriding resourcepack requirement.";
        @Comment("Placeholders: %version%")
        @Config
        public String version = "&f This server is using version &a%version%&f of QualityArmory";
        @Config
        public String changelogHeader = "--==Changelog==--";
        @Comment("Placeholders: %state% (true or false)")
        @Config
        public String debugToggled = " Console debugging set to %state%";
    }

    @Section
    @Comment("Lines of the /qa help message")
    public static class Help {
        @Config
        public String header = " Commands:";
        @Config
        public String give = "&6/QA give <Item> [player] [amount]:&7 Gives the sender the item specified (guns, ammo, misc.)";
        @Config
        public String craft = "&6/QA craft [Item]:&7 Opens the crafting menu.";
        @Config
        public String shop = "&6/QA shop: &7Opens the shop menu";
        @Config
        public String getResourcepack = "&6/QA getResourcepack: &7Sends the link to the resourcepack. Disables the resourcepack prompts until /qa sendResourcepack is used";
        @Config
        public String sendResourcepack = "&6/QA sendResourcepack: &7Sends the resourcepack prompt. Enables the resourcepack prompt. Enabled by default";
        @Config
        public String reload = "&6/QA reload: &7Reloads all values in QA.";
        @Config
        public String gunsmith = "&6/QA gunsmith: &7Changes the attachments of the gun in your hand";
        @Config
        public String editor = "&6/QA editor: &7Creates and changes guns, ammo and armor in a menu";
        @Config
        public String createNewAmmo = "&6/QA createNewAmmo <name>: &7Creates a new ammo type using the item in your hand as a template";
    }

    @Section
    public static class Shop {
        @Comment("Placeholders: %item%, %cost%")
        @Config(oldPath = "Shop_Confirm")
        public String purchaseConfirm = "&aYou have purchased %item% for $%cost%!";
        @Config(oldPath = "NoMoney")
        public String noMoney = "You do not have enough money to buy this.";
        @Config
        public String noEconomy = "ECONOMY NOT ENABLED. REPORT THIS TO THE OWNER!";
    }

    @Section
    public static class Crafting {
        @Config(oldPath = "Missing_Ingredients")
        public String missingIngredients = "You do not have all the materials needed to craft this.";
        @Config(oldPath = "NoPermAnvilMessage")
        public String noAnvilPermission = " &a You do not have permission to use this armory bench. Shift+Click to access anvil.";
    }

    @Section
    public static class Resourcepack {
        @Config(oldPath = "NoResourcepackMessage1")
        public String downloading = " &c&l Downloading Resourcepack...";
        @Config(oldPath = "NoResourcepackMessage2")
        public String acceptPrompt = " &f Accept the resourcepack to see the custom items";
        @Config(oldPath = "Kick_message_if_player_denied_request")
        public String kickMessage = "&c You have been kicked because you did not accept the resourcepack. \n&f If you want to rejoin the server, edit the server entry and set \"Resourcepack Prompts\" to \"Accept\" or \"Prompt\"";
        @Config(oldPath = "Resourcepack_InCaseOfCrash")
        public String crashHelp = "In case the resourcepack crashes your client, reject the request and use /qa getResourcepack to get the resourcepack.";
        @Config(oldPath = "Resourcepack_Download")
        public String download = "Download this resourcepack and enable it to see the custom items (Note that it may take some time to load)";
        @Config(oldPath = "Resourcepack_NowBypass")
        public String nowBypassing = "By issuing this command, you are now added to a whitelist for the resourcepack. You should no longer see the prompt";
        @Config(oldPath = "Resourcepack_NowOptIn")
        public String nowOptedIn = "By issuing this command, you have been removed from the whitelist. You will now receive the resourcepack prompt";
    }

    /**
     * Lore labels. Items store their data in NBT; the labels are only parsed for items created before v3.
     */
    @Section
    @Comment({"Item lore labels. Items keep their data in NBT, so these can be changed freely;",
            "they are only read back from items created before QualityArmory v3"})
    public static class Lore {
        @Config(oldPath = "Lore_Ammo")
        public String ammo = "&aAmmo";
        @Config(oldPath = "lore_bullets")
        public String bullets = "&aBullets";
        @Config(oldPath = "Lore_Damage")
        public String damage = "&aDamage";
        @Config(oldPath = "Lore_Durib")
        public String durability = "Durability";
        @Config(oldPath = "Lore_ingredients")
        public String ingredients = "Ingredients";
        @Config(oldPath = "Lore_Variants")
        public String variant = "&7Varient:";
        @Config(oldPath = "Lore_Varients")
        public String variantLegacy = "&7Varient:";
        @Config(oldPath = "Lore_Price")
        public String price = "&6Price: ";
        @Config(oldPath = "Lore_DamagePerSecond")
        public String dps = "&2DPS";
        @Config(oldPath = "Lore_Crafts")
        public String crafts = "Crafts";
        @Config(oldPath = "Lore_Returns")
        public String returns = "Returns";
        @Comment("Added to guns that support 1.8 clients, when ViaRewind is installed")
        @Config
        public String legacyWeapon = "&71.8 Weapon";

        public Controls controls = new Controls();

        @Section
        public static class Controls {
            @Config(oldPath = "Lore-LMB-Single")
            public String singleFire = "&8[LMB] to use Single-fire mode";
            @Config(oldPath = "Lore-LMB-FullAuto")
            public String fullAuto = "&8[Sneak]+[LMB] to use Automatic-fire";
            @Config(oldPath = "Lore-RMB-Reload")
            public String reload = "&8[RMB] to reload";
            @Config(oldPath = "Lore-Ironsights-RMB")
            public String ironsightsRightClick = "&8[RMB] to open ironsights";
            @Config(oldPath = "Lore-Ironsights-Sneak")
            public String ironsightsSneak = "&8[Sneak] to open ironsights";
            @Config(oldPath = "Lore-Reload-Dropitem")
            public String reloadDrop = "&8[DropItem] to reload";
            @Config(oldPath = "Lore-Reload-RMB")
            public String reloadRightClick = "&8[RMB] to reload";
            @Config(oldPath = "Lore-Helmet-RMB")
            public String equipHelmet = "&8[RMB] to equip helmet.";
            @Config
            public String customize = "&8[RMB in the inventory] to customize";
        }
    }

    @Section
    @Comment("Gun states shown in the item name and hotbar")
    public static class Weapon {
        @Config(oldPath = "Reloading_Message")
        public String reloading = "[Reloading...]";
        @Comment("Placeholders: %total% (ammo in the inventory)")
        @Config(oldPath = "State_AmmoCount")
        public String ammoCount = "[%total%]";
        @Config(oldPath = "State_OutOfAmmo")
        public String outOfAmmo = "[Out of Ammo]";
        @Comment({"Placeholders: %name%, %amount% (bullets loaded), %max% (magazine size),",
                "%state% (one of reloading, ammo-count or out-of-ammo)"})
        @Config(oldPath = "HotbarMessage")
        public String hotbarFormat = "%name% = %amount%/%max% %state%";
        @Comment({"Death message of players killed with a gun. Guns can have their own with killed-by-message in their file.",
                "Placeholders: %player%, %killer%, %name% (name of the gun)"})
        @Config
        public String deathMessage = "%player% was shot by %killer% using a %name%";
    }

    @Section
    public static class Grenade {
        @Config(oldPath = "grenadePull")
        public String pullPin = " Pull the pin first...";
        @Config(oldPath = "grenadeAlreadyPulled")
        public String alreadyPulled = "You already pulled the pin!";
    }

    @Section
    public static class Medkit {
        @Config(oldPath = "Medkit-FullyHealed")
        public String fullyHealed = "&fYou are fully healed. No need for this right now!";
        @Comment("Placeholders: %player%")
        @Config(oldPath = "Medkit-FullyHealed-Other")
        public String fullyHealedOther = "&f%player% is already fully healed. No need for this right now!";
        @Config(oldPath = "Medkit-Healing")
        public String healing = "Healing";
        @Comment("Placeholders: %percent%")
        @Config
        public String healingProgress = "%percent% percent!";
        @Config(oldPath = "Medkit-Bleeding")
        public String bleedingRate = "Blood-Loss Rate:";
    }

    @Section
    public static class Bleeding {
        @Config(oldPath = "Bleeding.StartBleeding")
        public String start = "&cYOU ARE BLEEDING! FIND A MEDKIT TO STOP THE BLEEDING!";
        @Config(oldPath = "Bleeding.ProtectedByKevlar")
        public String protectedByKevlar = "&aYour Kevlar vest protected you from that bullet!";
    }

    @Section
    public static class AmmoBag {
        @Config(oldPath = "AmmoBag.current")
        public String ammo = "&aAmmo: ";
        @Config(oldPath = "AmmoBag.type")
        public String type = "&aAmmo Type: ";
    }

    @Section
    @Comment("Names of the gun stats shown in item lores")
    public static class Stats {
        @Config
        public String damage = "Damage";
        @Config
        public String headshot = "Headshot damage";
        @Config
        public String range = "Range";
        @Config
        public String recoil = "Recoil";
        @Config
        public String sway = "Spread";
        @Config
        public String hipSway = "Hip fire spread";
        @Config
        public String magazine = "Magazine";
        @Config
        public String reloadTime = "Reload time";
        @Config
        public String fireRate = "Fire rate";
        @Config
        public String shotDelay = "Shot delay";
        @Config
        public String pellets = "Bullets per shot";
        @Config
        public String zoom = "Zoom";
        @Config
        public String volume = "Noise";
        @Config
        public String durability = "Durability";
        @Config
        public String weight = "Weight";
        @Config
        public String knockback = "Knockback";
        @Config
        public String explosionRadius = "Explosion radius";
        @Config
        public String bulletSpeed = "Bullet speed";
        @Config
        public String penetration = "Penetration";
    }

    @Section
    @Comment("The menus of /qa editor")
    public static class Editor {
        @Config
        public String title = "&8Item editor";
        @Config
        public String guns = "&cGuns";
        @Config
        public String ammo = "&6Ammo";
        @Config
        public String armor = "&bArmor";
        @Config
        public String clickToEdit = "&eLeft click to edit";
        @Config
        public String clickToCopy = "&eRight click to create a copy";
        @Comment("Placeholders: %item%")
        @Config
        public String askName = "&7Write the name of the copy of &f%item%&7, such as &fmy_gun";
        @Comment("Placeholders: %setting%")
        @Config
        public String askValue = "&7Write the new value of &f%setting%";
        @Config
        public String chatCancel = "&8Write cancel to go back";
        @Config
        public String invalidName = "&cThat name is taken, or has something else than letters, numbers and _";
        @Config
        public String invalidValue = "&cThat value isn't valid here.";
        @Config
        public String notEditable = "&cThis item doesn't come from a file of QualityArmory.";
        @Config
        public String notSaved = "&cThe file could not be saved. The console has the details.";
        @Comment("Placeholders: %item%")
        @Config
        public String saved = "&a\u2714 &f%item% &7saved";
        @Config
        public String on = "&aYes";
        @Config
        public String off = "&cNo";
        @Config
        public String defaultValue = "&8default";
        @Config
        public String before = "&8Before: &7";
        @Comment("Placeholders: %step%, %big%")
        @Config
        public String hintNumber = "&8[Click] +%step%  [RMB] -%step%  [Shift] %big%  [Q] write it";
        @Config
        public String hintToggle = "&8[Click] to change";
        @Config
        public String hintChoice = "&8[Click] next  [RMB] previous  [Q] write it";
        @Config
        public String hintText = "&8[Click] to write it in the chat";
        @Comment("Placeholders: %separator%")
        @Config
        public String hintList = "&8[Click] to write it, with %separator% between values  [RMB] removes the last";
        @Config
        public String hintReset = "&8[Ctrl]+[Q] uses the default";
        @Config
        public String back = "&cBack";
        @Config
        public String backLore = "&7Changes that aren't saved are lost";
        @Config
        public String undo = "&eUndo";
        @Config
        public String save = "&aSave";
        @Config
        public String saveLore = "&7Updates the item for everyone";
        @Config
        public String testGun = "&eTest gun";
        @Config
        public String testGunDescription = "&7Only this gun has your changes, as you make them";
        @Config
        public String testGunGiven = "&7Shoot with it, then use &f/qa editor &7to continue.";
        @Config
        public String testGunLore = "&d\u270e Test gun";
        @Config
        public String range = "&eTest range";
        @Config
        public String rangeLore = "&7Places targets where you look, or removes them";
        @Config
        public String rangePlaced = "&7Targets placed. They show the damage and never die.";
        @Config
        public String rangeRemoved = "&7Targets removed.";
        @Comment("Placeholders: %distance%")
        @Config
        public String target = "&7%distance% m";
        @Comment("Placeholders: %damage%, %dps%, %total%")
        @Config
        public String targetHit = "&f%damage% &8| &6%dps% DPS";
        @Comment("Placeholders: %damage%, %dps%, %total%")
        @Config
        public String targetHeadshot = "&c\u2620 %damage% &8| &6%dps% DPS";
    }

    @Section
    @Comment("Names start with the color used for the items")
    public static class Rarities {
        @Config
        public String lore = "&7Rarity: ";
        @Config
        public String common = "&fCommon";
        @Config
        public String uncommon = "&aUncommon";
        @Config
        public String rare = "&9Rare";
        @Config
        public String epic = "&5Epic";
        @Config
        public String legendary = "&6Legendary";
        @Config
        public String mythic = "&dMythic";
    }

    @Section
    public static class Armor {
        @Config
        public String armorClass = "&7Armor class: &f";
        @Config
        public String plates = "&7Plates: ";
        @Config
        public String equip = "&8[RMB] to wear";
        @Config
        public String platesBroken = "&cYour armor plates broke!";
        @Comment("Placeholders: %armor%")
        @Config
        public String platesReplaced = "&a\u2714 &7New plates in &f%armor%";
        @Config
        public String nothingToRepair = "&7Your armor plates are fine.";
    }

    @Section
    @Comment("Fire modes, heat and jams")
    public static class FireModes {
        @Config
        public String semi = "&eSemi";
        @Config
        public String burst = "&6Burst";
        @Config
        public String auto = "&cAuto";
        @Config
        public String safe = "&aSafe";
        @Config
        public String lore = "Mode";
        @Config
        public String safetyOn = "&aThe safety is on";
        @Config
        public String switchMode = "&eClick to switch &8or [Sneak]+[F]";
        @Config
        public String jammed = "&c&lJAMMED &7Click to clear";
        @Config
        public String clearingJam = "&7Clearing...";
        @Config
        public String jamCleared = "&aReady";
        @Config
        public String overheated = "&c&lOVERHEATED";
    }

    @Section
    public static class Attachments {
        @Config
        public String slotSight = "Sight";
        @Config
        public String slotBarrel = "Barrel";
        @Config
        public String slotUnderbarrel = "Underbarrel";
        @Config
        public String slotMagazine = "Magazine";
        @Config
        public String slotLaser = "Laser";
        @Config
        public String slotSkin = "Skin";
        @Config
        public String slotCounter = "Kill counter";
        @Comment("Placeholders: %kills%")
        @Config
        public String kills = "&6\u2620 &7Kills: &f%kills%";
        @Comment("Placeholders: %name%")
        @Config
        public String named = "&a\u2714 &7Your gun is now called &f%name%";
        @Config
        public String nameRemoved = "&7The gun has its own name again.";
        @Config
        public String nameTag = "&7Name tag: &8none";
        @Config
        public String nameTagLore = "&8Rename a name tag in an anvil, then click your gun with it";
        @Config
        public String clickToName = "&eClick to use your name tag";
        @Config
        public String slot = "&7Slot: &f";
        @Config
        public String nightVision = "&aNight vision &7while aiming";
        @Config
        public String howToAttach = "&8Click a gun in your inventory with this to attach it";
        @Comment("Placeholders: %attachment%, %gun%")
        @Config
        public String attached = "&a✔ &f%attachment% &7attached to &f%gun%";
        @Comment("Placeholders: %attachment%, %gun%")
        @Config
        public String detached = "&7Removed &f%attachment% &7from &f%gun%";
        @Comment("Placeholders: %attachment%, %gun%")
        @Config
        public String doesNotFit = "&c%attachment% &cdoes not fit on &f%gun%";
        @Config
        public String noSlots = "&cThis gun can't be customized.";
        @Config
        public String reloading = "&cWait until the gun is reloaded.";
        @Config
        public String menuTitle = "&8Gunsmith";
        @Comment("Placeholders: %slot%")
        @Config
        public String emptySlot = "&7%slot%: &8empty";
        @Comment("Placeholders: %count%")
        @Config
        public String emptySlotLore = "&8%count% in your inventory fit here";
        @Config
        public String clickToDetach = "&eClick to remove";
        @Config
        public String clickToAttach = "&eClick to attach";
        @Config
        public String statsTitle = "&6&lStats";
        @Config
        public String nothingToAttach = "&7No attachments for this gun in your inventory";
    }

    public MessagesConfig(String language) {
        super(prepareFile(language), QAMain.getInstance().getLogger());

        // Pre-v3 flat keys. Renamed keys are moved through oldPath
        migration(1, config -> {
            move("EntityType", MATERIALS_PATH);

            // Medkit numbers are gameplay settings, they now live in config.yml
            MainConfig main = QAMain.getConfiguration();
            boolean mainChanged = false;
            if (config.contains("Medkit-HEALING_HEARTS_AMOUNT")) {
                main.set("medkit.heal-amount", config.getDouble("Medkit-HEALING_HEARTS_AMOUNT"));
                config.set("Medkit-HEALING_HEARTS_AMOUNT", null);
                mainChanged = true;
            }
            if (config.contains("Medkit-HEALING_WEAPPING_DELAY_IN_SECONDS")) {
                main.set("medkit.heal-delay-seconds", config.getDouble("Medkit-HEALING_WEAPPING_DELAY_IN_SECONDS"));
                config.set("Medkit-HEALING_WEAPPING_DELAY_IN_SECONDS", null);
                mainChanged = true;
            }
            if (mainChanged) {
                main.save();
                main.load();
            }

            // Messages that are no longer used
            config.set("ShopName", null);
            config.set("CraftingBenchName", null);
            config.set("gui.prevPage", null);
            config.set("gui.nextPage", null);
            config.set("Medkit-Lore_RMB", null);
            config.set("Bleeding.Losingconsciousness", null);
        });
    }

    /**
     * Picks the messages file for a language. If it doesn't exist yet, the file from the
     * pre-v3 name ({@code message_<language>.yml}) is moved over, or the bundled translation is copied.
     */
    @SuppressWarnings("ResultOfMethodCallIgnored")
    private static File prepareFile(String language) {
        QAMain plugin = QAMain.getInstance();
        File folder = new File(plugin.getDataFolder(), "lang");
        if (folder.exists() && !folder.isDirectory())
            folder.delete();
        folder.mkdirs();

        File file = new File(folder, "messages_" + language + ".yml");
        if (file.exists()) return file;

        File legacy = new File(folder, "message_" + language + ".yml");
        if (legacy.exists()) {
            if (legacy.renameTo(file)) return file;
            plugin.getLogger().warning("Could not rename " + legacy.getName() + " to " + file.getName() + ". Using the old file name.");
            return legacy;
        }

        try (InputStream stream = plugin.getResource("lang/messages_" + language + ".yml")) {
            if (stream != null)
                Files.copy(stream, file.toPath());
        } catch (IOException e) {
            plugin.handleException(e);
        }
        return file;
    }

    /**
     * Replaces {@code %key%} placeholders in a message.
     *
     * @param message      The message
     * @param placeholders Pairs of placeholder name (without the percent signs) and value
     * @return The formatted message
     */
    public static String format(String message, Object... placeholders) {
        for (int i = 0; i + 1 < placeholders.length; i += 2)
            message = message.replace("%" + placeholders[i] + "%", String.valueOf(placeholders[i + 1]));
        return message;
    }

    /**
     * Gets the translated display name of a material, used in crafting ingredient lists.
     * Missing materials are added to the file with their material name; call {@link #saveIfChanged()} to persist them.
     *
     * @param material The material name
     * @return The colorized display name
     */
    public String getMaterialName(String material) {
        String path = MATERIALS_PATH + "." + material;
        String value = this.config.getString(path);
        if (value == null) {
            this.config.set(path, material);
            this.dirty = true;
            value = material;
        }
        return LocalUtils.colorize(value);
    }

    /**
     * Saves the file if {@link #getMaterialName(String)} added new entries.
     */
    public void saveIfChanged() {
        if (!this.dirty) return;
        this.save();
        this.dirty = false;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected Object transformValue(Field field, Object value) {
        if (value instanceof String)
            return LocalUtils.colorize((String) value);
        if (value instanceof List) {
            List<Object> result = new ArrayList<>();
            for (Object entry : (List<Object>) value)
                result.add(entry instanceof String ? LocalUtils.colorize((String) entry) : entry);
            return result;
        }
        return value;
    }

    @Override
    public int getVersion() {
        return 1;
    }

    @Override
    protected String[] getHeader() {
        return new String[]{
                "QualityArmory messages",
                "Color codes (&a) and hex colors (&#55ff55, 1.16+) are supported. Use /qa reload to apply changes."
        };
    }
}
