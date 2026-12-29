package me.zombie_striker.qg.guns.reloaders;

import me.zombie_striker.qg.registration.RegistrationManager;

import java.util.HashMap;

public class ReloadingManager {

	
	public static final String SINGLE_RELOAD = ("SingleBulletReload");
	public static final String PUMP_ACTION_RELOAD = ("PumpActionReload");
	public static final String SLIDE_RELOAD = ("SlideReload");
	public static final String M1GARAND_RELOAD=("M1GarandReload");

	private static final RegistrationManager<ReloadingHandler> REGISTRY = new RegistrationManager<>();
	/** The registered handlers by name. Use {@link #add} to register one. */
	public static final HashMap<String, ReloadingHandler> handlers = REGISTRY.getItems();

	public static void add(ReloadingHandler c) {
		REGISTRY.register(c.getName(), c);
	}

	public static ReloadingHandler getHandler(String name) {
		return REGISTRY.get(name);
	}
}
