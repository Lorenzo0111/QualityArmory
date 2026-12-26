package me.zombie_striker.qg.boundingbox;

import me.zombie_striker.qg.handlers.BoundingBoxUtil;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Slime;

/**
 * Slimes and magma cubes. They are cubes that grow with their size and have no head.
 */
public class SlimeBoundingBox implements AbstractBoundingBox {

	/** Width and height of a slime of size 1, in blocks. */
	private static final double WIDTH_PER_SIZE = 0.52;

	private double width(Entity base) {
		return WIDTH_PER_SIZE * (base instanceof Slime ? ((Slime) base).getSize() : 1);
	}

	@Override
	public boolean intersects(Entity shooter, Location check, Entity base) {
		return intersectsBody(check, base);
	}

	@Override
	public boolean allowsHeadshots() {
		return false;
	}

	@Override
	public boolean intersectsHead(Location check, Entity base) {
		return false;
	}

	@Override
	public boolean intersectsBody(Location check, Entity base) {
		double width = width(base);
		// Small slimes fall further than their height in a tick, so the fall can't be subtracted from it
		double fall = Math.min(0, base.getVelocity().getY());
		return BoundingBoxUtil.within2D(base, check, width / 2, width - fall, width / 2);
	}

	@Override
	public double maximumCheckingDistance(Entity base) {
		// The distance is measured to the feet, so big slimes also need their height
		return width(base) * 1.5;
	}

}
