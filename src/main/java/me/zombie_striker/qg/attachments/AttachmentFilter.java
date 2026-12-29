package me.zombie_striker.qg.attachments;

import me.zombie_striker.qg.guns.Gun;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Which guns something can be used on. An empty list allows every gun.
 */
public final class AttachmentFilter implements Predicate<Gun> {
    private final Set<String> weaponTypes;
    private final Set<String> guns;
    private final Set<String> excludedGuns;

    public AttachmentFilter(List<String> weaponTypes, List<String> guns, List<String> excludedGuns) {
        this.weaponTypes = lowerCase(weaponTypes);
        this.guns = lowerCase(guns);
        this.excludedGuns = lowerCase(excludedGuns);
    }

    @Override
    public boolean test(Gun gun) {
        String name = gun.getName().toLowerCase(Locale.ROOT);
        if (excludedGuns.contains(name)) return false;
        if (guns.contains(name)) return true;
        if (!weaponTypes.isEmpty())
            return gun.getWeaponType() != null && weaponTypes.contains(gun.getWeaponType().name().toLowerCase(Locale.ROOT));
        return guns.isEmpty();
    }

    private static Set<String> lowerCase(List<String> values) {
        Set<String> result = new HashSet<>();
        if (values != null)
            for (String value : values)
                result.add(value.toLowerCase(Locale.ROOT));
        return result;
    }
}
