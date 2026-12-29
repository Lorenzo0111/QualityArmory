package me.zombie_striker.qg.guns.handling;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.handlers.ProtocolLibHandler;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Moves the view of the player when shooting, following the {@link RecoilPattern} of the gun.
 */
public final class Recoil {
    /** From this fire rate the recoil of several shots is applied together, or the view would stutter. */
    private static final int FAST_FIRE_RATE = 4;
    private static final int MERGE_TICKS = 3;
    /** How far the point the client is told to look at is. */
    private static final double LOOK_DISTANCE = 20;

    private Recoil() {
    }

    public static void apply(Player player, Gun gun) {
        if (gun.getRecoil() == 0) return;
        ShooterState state = QAMain.getPlayerState().getShooter(player.getUniqueId());
        int shot = state.countShot();
        RecoilPattern pattern = gun.getRecoilPattern();
        double yaw = gun.getRecoil() * pattern.getHorizontal(shot);
        double pitch = gun.getRecoil() * pattern.getVertical(shot);

        if (gun.getFireRate() < FAST_FIRE_RATE) {
            move(player, yaw, pitch, QAMain.getIntegrations().hasProtocolLib());
            return;
        }

        state.pendingYaw += yaw;
        state.pendingPitch += pitch;
        if (state.recoilScheduled) return;
        state.recoilScheduled = true;
        new FoliaRunnable() {
            @Override
            public void run() {
                double totalYaw = state.pendingYaw, totalPitch = state.pendingPitch;
                state.pendingYaw = 0;
                state.pendingPitch = 0;
                state.recoilScheduled = false;
                move(player, totalYaw, totalPitch, QAMain.getIntegrations().hasProtocolLib() && !QAMain.getIntegrations().hasViaVersion());
            }
        }.runTaskLater(QAMain.getInstance(), player, MERGE_TICKS);
    }

    private static void move(Player player, double yaw, double pitch, boolean usePackets) {
        if (usePackets && QAMain.isVersionHigherThan(1, 13))
            lookAt(player, yaw, pitch);
        else
            teleport(player, yaw, pitch);
    }

    private static void lookAt(Player player, double yaw, double pitch) {
        Vector direction = player.getLocation().getDirection();
        // About the same angle to the side as the vertical movement
        double angle = Math.atan(yaw / 30), cos = Math.cos(angle), sin = Math.sin(angle);
        double x = direction.getX() * cos - direction.getZ() * sin;
        double z = direction.getX() * sin + direction.getZ() * cos;
        ProtocolLibHandler.sendYawChange(player, new Vector(x, direction.getY() + pitch / 30, z).multiply(LOOK_DISTANCE));
    }

    private static void teleport(Player player, double yaw, double pitch) {
        Location moved = QAMain.getConfiguration().weapons.recoil.usePlayerMove
                ? QAMain.getPlayerState().getLastMoveLocation().get(player.getUniqueId()) : null;
        Location target = moved != null ? moved : player.getLocation();
        Vector velocity = player.getVelocity();
        Vector movement = velocity.clone().multiply(0.2);
        if (movement.getY() > -0.1 && movement.getY() < 0)
            movement.setY(0);
        target.add(movement);
        target.setYaw((float) (target.getYaw() + yaw));
        target.setPitch((float) Math.max(-90, target.getPitch() - pitch));

        // On Folia the teleport completes later, so the recoil state is only updated once it succeeded
        FoliaRunnable.teleport(player, target).thenAccept(success -> {
            if (!success) return;
            Runnable finish = () -> {
                player.setVelocity(velocity);
                QAMain.getPlayerState().getLastMoveLocation().put(player.getUniqueId(), target);
            };
            if (FoliaRunnable.isFolia())
                FoliaRunnable.runEntityTask(QAMain.getInstance(), player, finish);
            else
                finish.run();
        });
    }
}
