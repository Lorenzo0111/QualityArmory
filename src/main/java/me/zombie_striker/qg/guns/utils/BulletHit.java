package me.zombie_striker.qg.guns.utils;

import me.zombie_striker.qg.boundingbox.AbstractBoundingBox;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * An entity in the path of a bullet.
 */
final class BulletHit {
	final Entity entity;
	final AbstractBoundingBox box;
	/** The first point of the path that is inside the entity. */
	final Location location;
	/** Distance from the start of the shot to the point where the bullet hit the entity. */
	final double distance;

	BulletHit(Entity entity, AbstractBoundingBox box, Location location, double distance) {
		this.entity = entity;
		this.box = box;
		this.location = location;
		this.distance = distance;
	}

	boolean isHeadshot() {
		return box.allowsHeadshots() && box.intersectsHead(location, entity);
	}
}
