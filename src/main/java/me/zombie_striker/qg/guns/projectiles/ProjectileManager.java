package me.zombie_striker.qg.guns.projectiles;

import me.zombie_striker.qg.registration.RegistrationManager;

import java.util.HashMap;

public class ProjectileManager {

	public static final String EXPLODINGROUND = "ExplodingRound";
	public static final String RPG = "RPG";
	public static final String HOMING_RPG = "HomingRPG";
	public static final String MINI_NUKE = "MiniNuke";
	public static final String FIRE = "FlameThrower";
	
	private static final RegistrationManager<RealtimeCalculationProjectile> REGISTRY = new RegistrationManager<>();
	/** The registered handlers by name. Use {@link #add} to register one. */
	public static final HashMap<String, RealtimeCalculationProjectile> handlers = REGISTRY.getItems();

	public static void add(RealtimeCalculationProjectile c) {
		REGISTRY.register(c.getName(), c);
	}

	public static RealtimeCalculationProjectile getHandler(String name) {
		return REGISTRY.get(name);
	}
}
