package me.zombie_striker.qg.guns;

import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.guns.parts.GunLoadout;
import me.zombie_striker.qg.guns.parts.GunPart;
import org.bukkit.Material;

import static me.zombie_striker.qg.FoundationRegressionSuite.equal;
import static me.zombie_striker.qg.FoundationRegressionSuite.same;

public final class AssembledGunTest {
    private static final String KEY = "assembled-gun-test";

    public static void run() {
        boolean[] exists = {true};
        GunLoadout.registerResolver(KEY, (gun, value) -> exists[0] ? new GunPart() {
            @Override
            public void apply(Gun gun) {
                gun.setRecoil(7);
            }
        } : null);
        Gun type = new Gun("assembled_gun_test", MaterialStorage.getMS(Material.STONE, 4321, 0));
        double normal = type.getRecoil();
        GunLoadout removed = type.getLoadout().with(KEY, "removed.1");
        GunLoadout other = type.getLoadout().with(KEY, "other.1");
        Gun gun = type.assemble(removed);
        Gun otherGun = type.assemble(other);
        same(gun, type.assemble(removed), "items with the same loadout share the gun");
        equal(7.0, gun.getRecoil(), "parts change the gun");

        exists[0] = false;
        // Called on a customized gun, it has to reach the type
        gun.forgetAssembled(loadout -> loadout.get(KEY).startsWith("removed."));

        equal(normal, type.assemble(removed).getRecoil(), "a forgotten gun no longer has the part");
        same(otherGun, type.assemble(other), "other guns are kept");
    }
}
