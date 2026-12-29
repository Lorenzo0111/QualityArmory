package me.zombie_striker.qg.boundingbox;

import org.bukkit.Location;
import org.bukkit.entity.MagmaCube;
import org.bukkit.entity.Slime;
import org.bukkit.util.Vector;

import java.lang.reflect.Proxy;

import static me.zombie_striker.qg.FoundationRegressionSuite.check;

public final class SlimeBoundingBoxTest {
    public static void run() {
        SlimeBoundingBox box = new SlimeBoundingBox();
        Slime small = mob(Slime.class, 1, 0);
        MagmaCube large = mob(MagmaCube.class, 4, 0);

        check(box.intersectsBody(point(0.26, 0.52, 0), small), "size-one boundary is inclusive");
        check(!box.intersectsBody(point(0.27, 0.52, 0), small), "point beside a small slime misses");
        check(!box.intersectsBody(point(0, 0.53, 0), small), "point above a small slime misses");
        check(box.intersects(null, point(0.9, 1.8, 0), large), "the same dimensions scale for magma cubes");
        check(!box.intersectsBody(point(1.05, 1.8, 0), large), "point outside a scaled magma cube misses");
        check(!box.allowsHeadshots(), "slimes do not allow headshots");
        check(!box.intersectsHead(point(0, 1.8, 0), large), "an upper body hit is not a headshot");
        check(box.maximumCheckingDistance(large) > box.maximumCheckingDistance(small),
                "the prefilter must account for larger mobs");

        Slime falling = mob(Slime.class, 1, -0.9);
        check(box.intersectsBody(point(0, 0.25, 0), falling),
                "falling more than a body height per tick must not erase a small slime's hitbox");
        check(!box.intersectsBody(point(0, -0.01, 0), falling), "a point below the feet still misses");
    }

    private static Location point(double x, double y, double z) {
        return new Location(null, x, y, z);
    }

    private static <T extends Slime> T mob(Class<T> type, int size, double verticalVelocity) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getSize":
                            return size;
                        case "getLocation":
                            return point(0, 0, 0);
                        case "getVelocity":
                            return new Vector(0, verticalVelocity, 0);
                        default:
                            throw new UnsupportedOperationException(method.toString());
                    }
                }));
    }
}
