package me.zombie_striker.qg.miscitems;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.armor.ArmorPlateItem;
import me.zombie_striker.qg.config.items.MiscDefinition;
import me.zombie_striker.qg.guns.utils.WeaponType;
import me.zombie_striker.qg.registration.Registration;
import me.zombie_striker.qg.registration.RegistrationManager;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * The item types that can be used as {@code misc-type} in the misc files.
 */
public final class MiscItemManager {
    private static final RegistrationManager<MiscItemFactory> REGISTRY = new RegistrationManager<>();

    private MiscItemManager() {
    }

    public static void add(String miscType, MiscItemFactory factory) {
        REGISTRY.register(miscType, factory);
    }

    public static MiscItemFactory getFactory(String miscType) {
        return REGISTRY.get(miscType);
    }

    public static void registerDefaults() {
        REGISTRY.registerAll(
                type(WeaponType.MEDKIT, (def, ms, name, lore, ingredients, price) -> new MedKit(ms, def.name, name, ingredients, price)),
                type(WeaponType.AMMO_BAG, (def, ms, name, lore, ingredients, price) -> new AmmoBag(ms, def.name, name, ingredients, def.max, price)),
                new Registration<>("ARMOR_PLATE", (def, ms, name, lore, ingredients, price) -> new ArmorPlateItem(def.name, ms, name, lore, price, def.max)),
                type(WeaponType.MELEE, MiscItemManager::createMelee),
                throwable(WeaponType.GRENADES, Grenade::new),
                throwable(WeaponType.SMOKE_GRENADES, SmokeGrenades::new),
                throwable(WeaponType.INCENDARY_GRENADES, IncendaryGrenades::new),
                throwable(WeaponType.PROXYMINES, ProxyMines::new),
                throwable(WeaponType.STICKYGRENADE, StickyGrenades::new),
                throwable(WeaponType.MOLOTOV, Molotov::new),
                throwable(WeaponType.FLASHBANGS, Flashbang::new)
        );
    }

    private static CustomBaseObject createMelee(MiscDefinition def, MaterialStorage ms, String displayName, List<String> lore,
                                                ItemStack[] ingredients, int price) {
        MeleeItems melee = new MeleeItems(ms, def.name, displayName, ingredients, price, def.damage);
        melee.setSoundOnEquip(def.soundEquip);
        melee.setSoundOnEquipVolume((float) def.soundEquipVolume);
        melee.setSoundOnHit(def.soundMeleeHit);
        melee.setSoundOnHitVolume((float) def.soundMeleeHitVolume);
        return melee;
    }

    private static Registration<MiscItemFactory> type(WeaponType type, MiscItemFactory factory) {
        return new Registration<>(type.name(), factory);
    }

    private static Registration<MiscItemFactory> throwable(WeaponType type, ThrowableConstructor constructor) {
        return type(type, (def, ms, name, lore, ingredients, price) ->
                constructor.create(ingredients, price, def.damage, def.radius, def.name, name, lore, ms));
    }

    /** The constructor shared by every throwable item. */
    @FunctionalInterface
    private interface ThrowableConstructor {
        CustomBaseObject create(ItemStack[] ingredients, int cost, int damage, double radius, String name, String displayName,
                                List<String> lore, MaterialStorage storage);
    }
}
