package me.zombie_striker.qg.guns.utils;

import me.zombie_striker.qg.boundingbox.AbstractBoundingBox;
import me.zombie_striker.qg.boundingbox.BoundingBoxManager;
import org.bukkit.Location;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Finds the entities hit by the bullets of one shot. The nearby entities are only looked up once per shot,
 * and entities that are not close to the path of a bullet are skipped before their bounding box is checked.
 */
final class BulletTracer {
	/** How far from the area crossed by the bullets entities are looked up: they can be bigger than their vanilla hitbox. */
	private static final double LOOKUP_MARGIN = 8;
	/** Entities with a bounding box smaller than this are still checked if the bullet passes this close to them. */
	private static final double MIN_CHECK_RADIUS = 3;

	private final Entity shooter;
	private final Location start;
	private final Predicate<Entity> canHit;
	private List<Entity> nearby = Collections.emptyList();

	/**
	 * @param canHit whether a bullet can hit the entity. Only called for entities in the path of a bullet.
	 */
	BulletTracer(Entity shooter, Location start, Predicate<Entity> canHit) {
		this.shooter = shooter;
		this.start = start;
		this.canHit = canHit;
	}

	/**
	 * Looks up the entities around the paths that will be traced.
	 */
	void findNearby(Collection<Vector> directions, double maxDistance) {
		Vector min = start.toVector();
		Vector max = start.toVector();
		for (Vector direction : directions) {
			Vector end = start.toVector().add(direction.clone().multiply(maxDistance));
			min = Vector.getMinimum(min, end);
			max = Vector.getMaximum(max, end);
		}
		Location center = min.clone().midpoint(max).toLocation(start.getWorld());
		Vector size = max.subtract(min).multiply(0.5);

		this.nearby = new ArrayList<>();
		for (Entity entity : start.getWorld().getNearbyEntities(center, size.getX() + LOOKUP_MARGIN,
				size.getY() + LOOKUP_MARGIN, size.getZ() + LOOKUP_MARGIN)) {
			if (entity instanceof Damageable && entity != shooter)
				nearby.add(entity);
		}
	}

	/**
	 * @return The entities in the path of a bullet, closest first.
	 */
	List<BulletHit> trace(Vector direction, double maxDistance, double stepLength) {
		return trace(direction, maxDistance, stepLength, false);
	}

	/**
	 * @param open whether nothing blocks the end of the path. Entities that stand past it are then hit if their
	 *             bounding box reaches the path: it can be shorter than the distance to their feet.
	 * @return The entities in the path of a bullet, closest first.
	 */
	List<BulletHit> trace(Vector direction, double maxDistance, double stepLength, boolean open) {
		List<BulletHit> hits = new ArrayList<>();
		Vector step = direction.clone().multiply(stepLength);
		for (Entity entity : nearby) {
			// An earlier bullet of this shot can have removed or teleported it
			if (!start.getWorld().equals(entity.getWorld()) || (!(entity instanceof LivingEntity) && !entity.isValid()))
				continue;
			Location location = entity.getLocation();
			double entityDistance = location.distance(start);
			boolean past = entityDistance >= maxDistance;
			if (past && !open)
				continue;

			AbstractBoundingBox box = BoundingBoxManager.getBoundingBox(entity);
			double checkDistance = box.maximumCheckingDistance(entity);
			// The distance is measured to the feet, which matters when the path is short or starts next to the entity
			double reach = checkDistance;
			if (open && (past || entityDistance < checkDistance + MIN_CHECK_RADIUS))
				reach += MIN_CHECK_RADIUS;
			if (past && entityDistance - reach >= maxDistance)
				continue;
			if (!passesClose(direction, location.add(entity.getVelocity()), Math.max(checkDistance, MIN_CHECK_RADIUS)))
				continue;

			// Only check the part of the path that is close to the entity
			double startDistance = Math.max(entityDistance - reach, 0);
			Location test = start.clone().add(direction.clone().multiply(startDistance));
			for (double distance = startDistance; distance < entityDistance + checkDistance; distance += stepLength) {
				test.add(step);
				if (box.intersects(shooter, test, entity)) {
					double hitDistance = test.distance(start);
					if ((hitDistance <= maxDistance || !past && reachesPath(entity, direction, maxDistance)) && canHit.test(entity))
						hits.add(new BulletHit(entity, box, test, hitDistance));
					break;
				}
			}
		}
		hits.sort(Comparator.comparingDouble(hit -> hit.distance));
		return hits;
	}

	/**
	 * Finds the other players a bullet passes close to.
	 */
	void forEachPlayerNear(Vector direction, double distance, double radius, Consumer<Player> action) {
		for (Entity entity : nearby) {
			if (!(entity instanceof Player) || !start.getWorld().equals(entity.getWorld())) continue;
			Vector toPlayer = ((Player) entity).getEyeLocation().toVector().subtract(start.toVector());
			double along = toPlayer.dot(direction);
			if (along >= 0 && along <= distance && toPlayer.lengthSquared() - along * along <= radius * radius)
				action.accept((Player) entity);
		}
	}

	/**
	 * Whether the entity is around the path before the block that stops the bullet. Only needed when the hit point is
	 * past that block, so bullets don't hit big entities that are behind it.
	 */
	private boolean reachesPath(Entity entity, Vector direction, double maxDistance) {
		double half = maxDistance / 2;
		Location center = start.clone().add(direction.clone().multiply(half));
		return start.getWorld().getNearbyEntities(center, half, half, half).contains(entity);
	}

	/**
	 * Whether the path of the bullet, seen from above, passes within a radius of the location.
	 */
	private boolean passesClose(Vector direction, Location location, double radius) {
		double x = location.getX() - start.getX();
		double z = location.getZ() - start.getZ();
		double length = Math.hypot(direction.getX(), direction.getZ());
		double distance = length < 1.0E-6 ? Math.hypot(x, z) : Math.abs(x * direction.getZ() - z * direction.getX()) / length;
		return distance <= radius;
	}
}
