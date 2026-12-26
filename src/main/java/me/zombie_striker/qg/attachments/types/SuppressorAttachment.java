package me.zombie_striker.qg.attachments.types;

import me.zombie_striker.qg.attachments.Attachment;
import me.zombie_striker.qg.attachments.AttachmentSettings;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.utils.WeaponSounds;

import java.util.Collections;

/**
 * Hides the shooter: another shot sound, and no muzzle smoke or flash. Option {@code sound}: the shot sound.
 */
public class SuppressorAttachment extends Attachment {
    private final String sound;

    public SuppressorAttachment(AttachmentSettings settings) {
        super(settings);
        this.sound = settings.getOption("sound", WeaponSounds.SILENCEDSHOT.getSoundName());
    }

    @Override
    protected void customize(Gun gun) {
        gun.setSounds(Collections.singletonList(sound));
        gun.setUseMuzzleSmoke(false);
        gun.setLightOnShoot(0);
    }
}
