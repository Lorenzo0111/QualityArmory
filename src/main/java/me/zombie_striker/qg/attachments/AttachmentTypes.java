package me.zombie_striker.qg.attachments;

import me.zombie_striker.qg.attachments.types.LaserAttachment;
import me.zombie_striker.qg.attachments.types.ScopeAttachment;
import me.zombie_striker.qg.attachments.types.StatAttachment;
import me.zombie_striker.qg.attachments.types.SuppressorAttachment;
import me.zombie_striker.qg.cosmetics.KillCounter;
import me.zombie_striker.qg.cosmetics.Skin;
import me.zombie_striker.qg.registration.RegistrationManager;

import java.util.Locale;

/**
 * The kinds of attachments that can be used as {@code type} in the attachment files.
 */
public final class AttachmentTypes {
    private static final RegistrationManager<AttachmentFactory> REGISTRY = new RegistrationManager<>();

    private AttachmentTypes() {
    }

    public static void add(String type, AttachmentFactory factory) {
        REGISTRY.register(type.toLowerCase(Locale.ROOT), factory);
    }

    public static AttachmentFactory get(String type) {
        return REGISTRY.get(type.toLowerCase(Locale.ROOT));
    }

    public static void registerDefaults() {
        add("stats", StatAttachment::new);
        add("scope", ScopeAttachment::new);
        add("suppressor", SuppressorAttachment::new);
        add("laser", LaserAttachment::new);
        add("skin", Skin::new);
        add("kill-counter", KillCounter::new);
    }
}
