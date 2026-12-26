package me.zombie_striker.qg.attachments.types;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.attachments.Attachment;
import me.zombie_striker.qg.attachments.AttachmentSettings;
import me.zombie_striker.qg.guns.Gun;

import java.util.List;

/**
 * Lets any gun aim down the sights. Option {@code night-vision}: see in the dark while aiming.
 */
public class ScopeAttachment extends Attachment {
    private final boolean nightVision;

    public ScopeAttachment(AttachmentSettings settings) {
        super(settings);
        this.nightVision = settings.getOption("night-vision", false);
    }

    @Override
    protected void addDetails(List<String> lore) {
        if (nightVision)
            lore.add(" " + QAMain.getMessages().attachments.nightVision);
    }

    @Override
    protected void customize(Gun gun) {
        gun.setHasIronsights(true);
        if (nightVision)
            gun.setNightVision(true);
    }
}
