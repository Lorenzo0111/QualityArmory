package me.zombie_striker.qg.config.items;

import me.zombie_striker.qg.config.system.Config;

import java.io.File;
import java.util.Collections;
import java.util.Map;

public class AmmoDefinition extends ItemDefinition {
    @Config
    public String skullOwner;
    @Config
    public String skullOwnerCustomUrl;
    @Config
    public double piercingSeverity = 0;
    /** How many armor classes the ammo ignores. */
    @Config
    public int armorPiercing = 0;

    /** How the bullets of the guns that use this ammo fly. */
    public BallisticsDefinition ballistics = new BallisticsDefinition();

    public AmmoDefinition(File file) {
        super(file);
    }

    @Override
    protected Map<String, String> typeRenames() {
        // Old name of max-item-stack; maxItemStack wins when both are set
        return Collections.singletonMap("maxAmount", "max-item-stack");
    }
}
