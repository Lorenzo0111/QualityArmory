package me.zombie_striker.qg.guns.utils;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.ballistics.Ballistics;
import me.zombie_striker.qg.guns.ballistics.BlockHardness;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A bullet that follows the {@link Ballistics} of its gun. It moves in straight lines, from one block that changes its
 * path to the next: all at once if it is instant, or a line per tick, bent by gravity, if it has a speed.
 */
final class Bullet {
    /** Slower bullets fall on the ground. */
    private static final double MIN_SPEED = 20;
    /** Bullets bounce below about 25 degrees from the surface. */
    private static final double MAX_RICOCHET_SINE = 0.42;
    private static final int MAX_RICOCHETS = 3;
    /** Part of the damage and speed that a bounce leaves. */
    private static final double RICOCHET_ENERGY = 0.6;
    /** Part of the damage lost when all the penetration is used. */
    private static final double PENETRATION_LOSS = 0.7;
    /** Players hear bullets that pass this close to them. */
    private static final double NEAR_MISS_RADIUS = 3;
    private static final double TICK = 1 / 20.0;

    private final Gun gun;
    private final Player shooter;
    private final Ballistics ballistics;
    private final double step;
    private final double range;
    private final Set<Entity> damaged = new HashSet<>();

    private final Location position;
    /** The direction, always of length 1. */
    private Vector direction;
    private double speed;
    private double damage;
    private double penetration;
    private double travelled = 0;
    private int ricochets = 0;
    private boolean alive = true;

    Bullet(Gun gun, Player shooter, Location start, Vector direction, double damage, double range, double step) {
        this.gun = gun;
        this.shooter = shooter;
        this.ballistics = gun.getBallistics();
        this.position = start.clone();
        this.direction = direction;
        this.damage = damage;
        this.range = range;
        this.step = step;
        this.speed = ballistics.getSpeed();
        this.penetration = ballistics.getPenetration();
    }

    void fire() {
        if (ballistics.hasTravelTime()) {
            tick();
            return;
        }
        while (alive)
            advance(range - travelled);
    }

    private void tick() {
        double left = speed * TICK;
        // A bounce or a wall splits the path of this tick
        while (alive && left > 0)
            left -= advance(Math.min(left, range - travelled));
        if (!alive) return;

        Vector velocity = direction.multiply(speed * (1 - ballistics.getDrag() * TICK));
        velocity.setY(velocity.getY() - ballistics.getGravity() * TICK);
        speed = velocity.length();
        if (speed < MIN_SPEED || !shooter.isOnline()) return;
        direction = velocity.multiply(1 / speed);

        // Scheduled again every tick, as the bullet can cross regions on Folia
        new FoliaRunnable() {
            @Override
            public void run() {
                tick();
            }
        }.runTaskLater(QAMain.getInstance(), position, 1);
    }

    /**
     * Moves in a straight line until something changes the path.
     *
     * @return The distance covered, also inside of blocks. At least one step, so bullets always make progress.
     */
    private double advance(double distance) {
        double before = travelled;
        double free = GunUtil.getTargetedSolidMaxDistance(direction.clone().multiply(step), position, distance);
        BulletTracer tracer = new BulletTracer(shooter, position, entity -> !damaged.contains(entity) && GunUtil.canHit(shooter, entity));
        tracer.findNearby(Collections.singletonList(direction), free);

        double covered = free;
        List<BulletHit> hits = tracer.trace(direction, free, step, free >= distance);
        for (BulletHit hit : hits) {
            if (damaged.add(hit.entity) && QualityArmory.allowGunsInRegion(hit.entity.getLocation(), shooter, hit.entity))
                BulletDamage.apply(gun, shooter, damage * ballistics.getDamageAt(travelled + hit.distance), direction.clone(), hit, damaged);
            if (!GunUtil.bulletContinuesThrough(hit.entity)) {
                covered = Math.min(hit.distance, free);
                alive = false;
                break;
            }
        }
        if (ballistics.hasTravelTime())
            tracer.forEachPlayerNear(direction, covered, NEAR_MISS_RADIUS, this::playNearMiss);

        BulletEffects.play(gun, shooter, position, direction, step, covered, travelled == 0,
                !ballistics.hasTravelTime() || ballistics.isTracer());
        position.add(direction.clone().multiply(covered));
        travelled += covered;

        if (alive && travelled >= range - step)
            alive = false;
        if (alive && free < distance)
            hitBlock();
        return Math.max(travelled - before, step);
    }

    private void playNearMiss(Player player) {
        if (Compat.PLAYER_SOUND_BY_NAME && !damaged.contains(player))
            player.playSound(player.getLocation(), WeaponSounds.BULLET_WHIZZ.getSoundName(), 0.7f,
                    0.9f + ThreadLocalRandom.current().nextFloat() * 0.3f);
    }

    private void hitBlock() {
        // Bullets also stop at chunks that aren't loaded: reading a block would load them
        if (!position.getWorld().isChunkLoaded(position.getBlockX() >> 4, position.getBlockZ() >> 4)) {
            alive = false;
            return;
        }
        Block block = position.getBlock();
        // The block can be gone: bullets break some of them. Only the ones that penetrate continue
        alive = block.getType() != Material.AIR && ricochet(block) || penetrate();
    }

    private boolean ricochet(Block block) {
        if (ricochets >= MAX_RICOCHETS || ballistics.getRicochetChance() <= 0 || !BlockHardness.canRicochet(block.getType()))
            return false;
        Location before = position.clone().subtract(direction.clone().multiply(step));
        Vector normal = getSurface(before.getBlock(), block);
        double sine = -direction.dot(normal);
        if (sine <= 0 || sine > MAX_RICOCHET_SINE || ThreadLocalRandom.current().nextDouble() >= ballistics.getRicochetChance())
            return false;

        ricochets++;
        damage *= RICOCHET_ENERGY;
        speed *= RICOCHET_ENERGY;
        direction.add(normal.multiply(2 * sine)).normalize();
        // Back outside of the block
        position.setX(before.getX());
        position.setY(before.getY());
        position.setZ(before.getZ());
        // A bounced bullet can hit the shooter's target again
        damaged.clear();
        if (Compat.WORLD_SOUND_BY_NAME)
            position.getWorld().playSound(position, WeaponSounds.BULLET_RICOCHET.getSoundName(), 1.2f,
                    0.9f + ThreadLocalRandom.current().nextFloat() * 0.3f);
        return true;
    }

    /**
     * @return The direction of the face through which the bullet entered the block.
     */
    private Vector getSurface(Block from, Block to) {
        int x = from.getX() - to.getX(), y = from.getY() - to.getY(), z = from.getZ() - to.getZ();
        if (Math.abs(x) + Math.abs(y) + Math.abs(z) == 1)
            return new Vector(x, y, z);
        // Slabs and stairs are entered from the air of their own block, and corners through two faces: use the flattest one
        if (y != 0 || x == 0 && z == 0)
            return new Vector(0, direction.getY() > 0 ? -1 : 1, 0);
        return Math.abs(direction.getX()) < Math.abs(direction.getZ()) ? new Vector(x, 0, 0) : new Vector(0, 0, z);
    }

    /**
     * Goes through solid blocks, until the bullet is out or has no strength left.
     */
    private boolean penetrate() {
        if (penetration <= 0) return false;
        double before = penetration;
        Vector move = direction.clone().multiply(step);
        while (travelled < range && position.getWorld().isChunkLoaded(position.getBlockX() >> 4, position.getBlockZ() >> 4)) {
            Block block = position.getBlock();
            if (block.getType() == Material.AIR || !GunUtil.isSolid(block, position)) {
                double used = (before - penetration) / ballistics.getPenetration();
                damage *= 1 - PENETRATION_LOSS * used;
                speed *= 1 - PENETRATION_LOSS * used;
                return true;
            }
            penetration -= BlockHardness.getResistance(block.getType()) * step;
            if (penetration <= 0) return false;
            position.add(move);
            travelled += step;
        }
        return false;
    }
}
