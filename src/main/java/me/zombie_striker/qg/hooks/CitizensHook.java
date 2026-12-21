package me.zombie_striker.qg.hooks;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.Nullable;

public class CitizensHook {

    /**
     * @return whether the Citizens NPC behind this entity is protected,
     * or null if Citizens is not enabled or the entity is not a Citizens NPC
     */
    public static @Nullable Boolean isProtected(Entity entity) {
        if (!Bukkit.getPluginManager().isPluginEnabled("Citizens")) return null;

        NPC npc = CitizensAPI.getNPCRegistry().getNPC(entity);
        return npc == null ? null : npc.isProtected();
    }
}
