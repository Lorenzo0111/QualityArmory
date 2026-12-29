package me.zombie_striker.qg.guns.utils;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QAWeaponDamageBlockEvent;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.handlers.ParticleHandlers;
import me.zombie_striker.qg.handlers.SoundHandler;
import me.zombie_striker.qg.hooks.CoreProtectHook;
import me.zombie_striker.qg.hooks.protection.ProtectionHandler;
import me.zombie_striker.qg.utils.BlockRegenData;
import me.zombie_striker.qg.utils.ErrorReporter;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import ru.beykerykt.minecraft.lightapi.common.LightAPI;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a bullet leaves behind: the trail, broken blocks, the muzzle flash and the sound of hit blocks.
 */
final class BulletEffects {

	private BulletEffects() {
	}

	/**
	 * @param distance how far the bullet went.
	 * @param muzzle   whether the bullet just left the gun.
	 * @param visible  whether the trail has particles. Blocks are broken either way.
	 */
	static void play(Gun g, Player p, Location start, Vector direction, double bulletStep, double distance, boolean muzzle,
					 boolean visible) {
		Set<Location> hitBlocks = new LinkedHashSet<>();
		// The hit sounds are played where the trail ends
		Location end = start.clone();
		if (QAMain.getConfiguration().features.enableBulletTrails)
			spawnTrail(g, p, end, direction, bulletStep, distance, hitBlocks, muzzle, visible);

		if (muzzle)
			lightMuzzle(g, p);

		if (QAMain.getConfiguration().features.breakBlockTextureIfShot && !hitBlocks.isEmpty()) {
			Sound sound = SoundHandler.getSoundWhenShot(end.getBlock());
			for (int i = 0; i < hitBlocks.size(); i++)
				end.getWorld().playSound(end, sound, 2, 1);
		}
	}

	/**
	 * Spawns the particles of the trail, moving the location along it, and breaks the destructable blocks on the way.
	 */
	private static void spawnTrail(Gun g, Player p, Location start, Vector normalizedDirection, double bulletStep, double distance,
								   Set<Location> hitBlocks, boolean muzzle, boolean visible) {
		if (muzzle && g.useMuzzleSmoke())
			ParticleHandlers.spawnMuzzleSmoke(p, start.clone().add(normalizedDirection.clone().multiply(bulletStep * 7)));

		List<Block> blocksThatWillBreak = new ArrayList<>();
		double smokeSpacing = Math.max(QAMain.getConfiguration().features.bulletTrailsSpacing, GunUtil.MIN_POSITIVE_STEP);
		Vector stepSmoke = normalizedDirection.clone().multiply(smokeSpacing);
		for (double dist = 0; dist < distance; dist += smokeSpacing) {
			start.add(stepSmoke);

			Block block = start.getBlock();
			if (block.getType() != Material.AIR) {
				boolean solid = GunUtil.isSolid(block, start);
				QAWeaponDamageBlockEvent blockevent = new QAWeaponDamageBlockEvent(p, g, block);
				Bukkit.getPluginManager().callEvent(blockevent);
				if (!blockevent.isCancelled()) {
					if (solid || GunUtil.isBreakable(block, start))
						hitBlocks.add(block.getLocation());

					// Read after the event, which can change the block
					Material type = block.getType();
					if ((QAMain.getBlockRules().isDestructable(type) || g.getBreakableMaterials().contains(type)) && ProtectionHandler.canBreak(start, p))
						blocksThatWillBreak.add(block);
				}

				if (!solid)
					continue;
			}

			if (visible)
				ParticleHandlers.spawnGunParticles(g, start);
		}

		breakBlocks(g, p, blocksThatWillBreak);
	}

	private static void breakBlocks(Gun g, Player p, List<Block> blocksThatWillBreak) {
		final Map<Block, BlockRegenData> regenBlocks = new HashMap<>();
		for (Block l : blocksThatWillBreak) {
			QAMain.DEBUG(() -> "Breaking " + l.getX() + " " + l.getY() + " " + l.getZ() + ": " + l.getType());
			QAWeaponDamageBlockEvent event = new QAWeaponDamageBlockEvent(p,g,l);
			Bukkit.getPluginManager().callEvent(event);
			if (!event.isCancelled()) {
				if (!l.getType().equals(Material.AIR)) regenBlocks.put(l,new BlockRegenData(l));
				if (QAMain.getConfiguration().world.regenDestructableBlocksAfter > 0) {
					l.setType(Material.AIR);
				} else {
					l.breakNaturally();
				}
				CoreProtectHook.logBreak(l,p);
			}
		}

		if (QAMain.getConfiguration().world.regenDestructableBlocksAfter > 0) {
			QAMain.DEBUG(() -> "Scheduling replacement of " + regenBlocks.size() + " blocks");
			new FoliaRunnable() {
				@Override
				public void run() {
					QAMain.DEBUG(() -> "Replacing " + regenBlocks.size() + " blocks");

					for (Block l : regenBlocks.keySet()) {
						final Block block = l;
						final BlockRegenData data = regenBlocks.get(l);
						FoliaRunnable.runRegionTask(QAMain.getInstance(), block.getLocation(), () -> {
							data.place(block.getLocation());
							CoreProtectHook.logPlace(block, p);
						});
					}
				}
			}.runTaskLater(QAMain.getInstance(), QAMain.getConfiguration().world.regenDestructableBlocksAfter * 20L);
		}
	}

	private static void lightMuzzle(Gun g, Player p) {
		try {
			if (Bukkit.getPluginManager().getPlugin("LightAPI") != null) {
				if (p.getEyeLocation().getBlock().getLightLevel() < g.getLightOnShoot()) {
					final Location loc = p.getEyeLocation().clone();
					LightAPI.get().setLightLevel(loc.getWorld().getName(),loc.getBlockX(),loc.getBlockY(),loc.getBlockZ(), g.getLightOnShoot());
					new FoliaRunnable() {

						@Override
						public void run() {
							LightAPI.get().setLightLevel(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), 0);
						}
					}.runTaskLater(QAMain.getInstance(), loc, 3);
				}
			}
		} catch (RuntimeException | LinkageError e5) {
			ErrorReporter.report("lighting the muzzle flash with LightAPI", e5);
		}
	}
}
