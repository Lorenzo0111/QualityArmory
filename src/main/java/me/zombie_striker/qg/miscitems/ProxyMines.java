package me.zombie_striker.qg.miscitems;

import me.zombie_striker.qg.utils.Compat;
import com.cryptomorin.xseries.particles.XParticle;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.handlers.GunDamageHandler;
import me.zombie_striker.qg.api.QAThrowableExplodeEvent;
import me.zombie_striker.qg.guns.utils.WeaponSounds;
import me.zombie_striker.qg.handlers.ExplosionHandler;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Bukkit;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.List;

public class ProxyMines extends Grenade {

	public ProxyMines(ItemStack[] ingg, double cost, double damage, double explosionreadius, String name,
					  String displayname, List<String> lore, MaterialStorage ms) {
		super(ingg, cost, damage, explosionreadius, name, displayname, lore, ms);
	}

	@Override
	public boolean onPull(Player thrower, ItemStack usedItem) {
		if(!QAMain.getConfiguration().features.enableAutoArmGrenades)
		if (ThrowableItemRegistry.containsKey(thrower)) {
			thrower.sendMessage(QAMain.getMessages().general.prefix + QAMain.getMessages().grenade.alreadyPulled);
			thrower.playSound(thrower.getLocation(), WeaponSounds.RELOAD_BULLET.getSoundName(), 1, 1);
			return true;
		}
		thrower.getWorld().playSound(thrower.getLocation(), WeaponSounds.RELOAD_MAG_IN.getSoundName(), 2, 1);
		final ThrowableHolder h = new ThrowableHolder(thrower.getUniqueId(), thrower, this);
		h.setTimer(new FoliaRunnable() {
			@Override
			public void run() {
				Entity holderEntity = h.getHolder();
				if (holderEntity == null) {
					cancel();
					return;
				}
				FoliaRunnable.runEntityTask(QAMain.getInstance(), holderEntity,
						() -> handleThrowableTick(h),
						() -> {
							ThrowableItemRegistry.remove(holderEntity);
							BukkitTask t = h.getTask();
							if (t != null) t.cancel();
						});
			}
		}.runTaskTimer(QAMain.getInstance(), 5, 1));
		ThrowableItemRegistry.put(thrower, h);
		return true;
	}

	private void handleThrowableTick(ThrowableHolder h) {
		//TODO: Write this bit that detect how close a player is.
		if(h.getSticky() == null){
			if(h.getHolder().getLocation().add(0.3,0,0).getBlock().getType().isSolid()){
				h.setSticky(BlockFace.EAST);
			}else if(h.getHolder().getLocation().add(-0.3,0,0).getBlock().getType().isSolid()){
				h.setSticky(BlockFace.WEST);
			}else if(h.getHolder().getLocation().add(0,0,0.3).getBlock().getType().isSolid()){
				h.setSticky(BlockFace.SOUTH);
			}else if(h.getHolder().getLocation().add(0,0,-0.3).getBlock().getType().isSolid()){
				h.setSticky(BlockFace.NORTH);
			}
		}
		if(h.getSticky()!=null){
			h.getHolder().setVelocity(new Vector(0,0.0,0));
		}
		if (!(h.getHolder() instanceof Player)) {
			h.setTicks(h.getTicks() + 1);
		}
		if (h.getTicks() >= 20) {
			boolean det = false;
			for(Entity e : h.getHolder().getNearbyEntities(radius,radius,radius)){
				if (e instanceof Player) {
					det = true;
					break;
				}
			}
			if(det){
				if (h.getHolder() instanceof Item) {
					Grenade.getGrenades().remove(h.getHolder());
					h.getHolder().remove();
				}
				if (QAMain.getConfiguration().features.enableExplosionDamage) {
					QAThrowableExplodeEvent event = new QAThrowableExplodeEvent(ProxyMines.this, h.getHolder().getLocation());
					Bukkit.getPluginManager().callEvent(event);
					if (!event.isCancelled()) ExplosionHandler.handleExplosion(h.getHolder().getLocation(), Math.toIntExact(Math.round(radius/2)), 1, Bukkit.getPlayer(h.getOwner()));
					QAMain.DEBUG("Using default explosions");
				}
				if (Compat.PARTICLES) {
					h.getHolder().getWorld().spawnParticle(XParticle.EXPLOSION_EMITTER.get(),
							h.getHolder().getLocation(), 0);
					h.getHolder().getWorld().playSound(h.getHolder().getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 8,
							0.7f);
				} else {
					h.getHolder().getWorld().playEffect(h.getHolder().getLocation(), Effect.valueOf("CLOUD"), 0);
					h.getHolder().getWorld().playSound(h.getHolder().getLocation(), Sound.valueOf("EXPLODE"), 8, 0.7f);
				}
				Player thro = Bukkit.getPlayer(h.getOwner());
				final Location holderLoc = h.getHolder().getLocation();
				for (Entity e : h.getHolder().getNearbyEntities(radius, radius, radius)) {
					if (e instanceof LivingEntity) {
						final LivingEntity target = (LivingEntity) e;
						FoliaRunnable.runEntityTask(QAMain.getInstance(), target, () -> {
							if (!ExplosionHandler.canAffect(holderLoc, target, thro)) return;
							double dam = (dmageLevel / target.getLocation().distance(holderLoc));
							QAMain.DEBUG(() -> "Grenade-Damaging " + target.getName() + " : " + dam + " DAM.");
							GunDamageHandler.damage(target, dam, thro, false);
						});
					}
				}
				ThrowableItemRegistry.remove(h.getHolder());
				if (h.getTask() != null) h.getTask().cancel();
			}
		}
	}

}
