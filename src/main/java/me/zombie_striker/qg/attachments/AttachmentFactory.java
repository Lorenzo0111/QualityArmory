package me.zombie_striker.qg.attachments;

/**
 * Creates the attachments of a type. Registered in {@link AttachmentTypes}.
 */
@FunctionalInterface
public interface AttachmentFactory {
    Attachment create(AttachmentSettings settings);
}
