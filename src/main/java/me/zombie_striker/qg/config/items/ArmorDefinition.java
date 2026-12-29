package me.zombie_striker.qg.config.items;

import me.zombie_striker.qg.config.system.Config;

import java.io.File;
import java.util.List;

public class ArmorDefinition extends ItemDefinition {
    @Config
    public String miscType;
    @Config
    public double maxProtectionHeight = 0;
    @Config
    public double minProtectionHeight = 0;
    @Config
    public int protection = 0;
    @Config
    public boolean stopsHeadshots = false;

    /** Where it is worn: head, chest, legs or feet. Null for helmets that protect a range of heights. */
    @Config
    public String slot;
    /** From 1 to 6. Each class stops more of the damage, minus the armor piercing of the ammo. */
    @Config
    public int armorClass = 1;
    /** Damage the plates absorb before they break, or 0 to never break. */
    @Config
    public int plates = 0;
    /** What is protected: head, chest, arms, legs and feet. Null uses what the slot covers. */
    @Config
    public List<String> covers;
    /** Change in movement speed while worn: -0.1 is 10% slower. */
    @Config
    public double speed = 0;
    /** A hex color for leather armor. */
    @Config
    public String color;
    /** The equipment model of the resourcepack shown on players (1.21.2+). */
    @Config
    public String model;

    public ArmorDefinition(File file) {
        super(file);
    }
}
