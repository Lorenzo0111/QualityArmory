package me.zombie_striker.qg.guns.handling;

import me.zombie_striker.qg.guns.utils.WeaponType;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Where the gun moves with each shot fired in a row. A pattern is always the same, so players can learn to
 * control it. The last few shots repeat for as long as the trigger is held.
 */
public final class RecoilPattern {
    /** Straight up. */
    public static final RecoilPattern VERTICAL = new RecoilPattern(0, new double[][]{{0, 1}});

    private static final Map<String, RecoilPattern> PRESETS = new HashMap<>();

    static {
        PRESETS.put("vertical", VERTICAL);
        PRESETS.put("rifle", new RecoilPattern(4, new double[][]{{0, 1}, {0, 1.1}, {0.1, 1.2}, {0.2, 1.1},
                {0.5, 0.9}, {0.6, 0.6}, {0.4, 0.4}, {-0.2, 0.4}, {-0.6, 0.5}, {-0.7, 0.4}, {-0.4, 0.5}, {0.3, 0.4}, {0.6, 0.5}}));
        PRESETS.put("smg", new RecoilPattern(2, new double[][]{{0, 0.8}, {0.2, 0.9}, {-0.3, 0.9}, {0.4, 0.7},
                {-0.5, 0.6}, {0.6, 0.5}, {-0.6, 0.5}, {0.5, 0.4}, {-0.4, 0.5}}));
        PRESETS.put("heavy", new RecoilPattern(3, new double[][]{{0, 1.2}, {-0.2, 1.2}, {-0.4, 1}, {-0.5, 0.7},
                {0.4, 0.6}, {0.8, 0.6}, {0.2, 0.5}, {-0.7, 0.6}}));
    }

    private final int loopFrom;
    /** Horizontal and vertical movement of each shot, as a part of the recoil of the gun. */
    private final double[][] shots;

    /**
     * @param loopFrom the first shot that repeats once the pattern ends.
     */
    public RecoilPattern(int loopFrom, double[][] shots) {
        if (shots.length == 0 || loopFrom < 0 || loopFrom >= shots.length)
            throw new IllegalArgumentException("A recoil pattern needs at least one shot to repeat");
        this.loopFrom = loopFrom;
        this.shots = shots;
    }

    /**
     * @return The pattern for automatic guns of a weapon type.
     */
    public static RecoilPattern preset(WeaponType type) {
        if (type == null) return VERTICAL;
        switch (type) {
            case RIFLE:
                return PRESETS.get("rifle");
            case SMG:
                return PRESETS.get("smg");
            case BIG_GUN:
                return PRESETS.get("heavy");
            default:
                return VERTICAL;
        }
    }

    /**
     * @param lines the name of a preset, or the {@code horizontal, vertical} movement of each shot.
     * @throws IllegalArgumentException if it isn't a valid pattern.
     */
    public static RecoilPattern parse(List<String> lines) {
        if (lines.size() == 1 && !lines.get(0).contains(",")) {
            RecoilPattern preset = PRESETS.get(lines.get(0).trim().toLowerCase(Locale.ROOT));
            if (preset == null) throw new IllegalArgumentException("unknown recoil pattern \"" + lines.get(0) + "\"");
            return preset;
        }
        double[][] shots = new double[lines.size()][];
        for (int i = 0; i < shots.length; i++) {
            String[] parts = lines.get(i).split(",");
            if (parts.length != 2) throw new IllegalArgumentException("\"" + lines.get(i) + "\" is not like 0.2, 1");
            // Also an IllegalArgumentException when it is not a number
            shots[i] = new double[]{Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim())};
        }
        return new RecoilPattern(shots.length / 2, shots);
    }

    public double getHorizontal(int shot) {
        return shots[index(shot)][0];
    }

    public double getVertical(int shot) {
        return shots[index(shot)][1];
    }

    private int index(int shot) {
        return shot < shots.length ? shot : loopFrom + (shot - loopFrom) % (shots.length - loopFrom);
    }
}
