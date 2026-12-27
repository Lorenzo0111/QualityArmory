package me.zombie_striker.customitemmanager;

import org.bukkit.Material;

import static me.zombie_striker.qg.FoundationRegressionSuite.check;
import static me.zombie_striker.qg.FoundationRegressionSuite.same;

public final class MaterialStorageTest {
    public static void run() {
        exactLookupKeepsMaterialDataAndVariantDistinct();
        oldestMatchingEntryWinsAcrossCacheHits();
        legacyMetadataSettersInvalidateCachedAliases();
    }

    private static void exactLookupKeepsMaterialDataAndVariantDistinct() {
        MaterialStorage original = MaterialStorage.getMS(Material.PAPER, 40, 7);
        MaterialStorage differentMaterial = MaterialStorage.getMS(Material.BOOK, 40, 7);
        MaterialStorage differentData = MaterialStorage.getMS(Material.PAPER, 41, 7);
        MaterialStorage differentVariant = MaterialStorage.getMS(Material.PAPER, 40, 8);
        check(original != differentMaterial, "material is part of the lookup");
        check(original != differentData, "model data is part of the lookup");
        check(original != differentVariant, "variant is part of the lookup");
        same(original, MaterialStorage.getMS(Material.PAPER, 40, 7), "an exact repeat is canonical");
        same(differentData, MaterialStorage.getMS(Material.PAPER, 41, 7), "the other data value stays canonical");
    }

    private static void oldestMatchingEntryWinsAcrossCacheHits() {
        MaterialStorage exact = MaterialStorage.getMS(Material.STICK, 80, 1);
        MaterialStorage wildcard = MaterialStorage.getMS(Material.STICK, -1, 1);
        same(exact, MaterialStorage.getMS(Material.STICK, 80, 1), "a later wildcard cannot override an exact entry");
        same(wildcard, MaterialStorage.getMS(Material.STICK, 81, 1), "wildcard matches new data");
        same(wildcard, MaterialStorage.getMS(Material.STICK, 81, 1), "a cached match retains the wildcard");
        check(wildcard != MaterialStorage.getMS(Material.STICK, 81, 2), "a data wildcard still requires the variant");
    }

    @SuppressWarnings("deprecation")
    private static void legacyMetadataSettersInvalidateCachedAliases() {
        MaterialStorage byOwner = MaterialStorage.getMS(Material.PLAYER_HEAD, 0, 11, "old-owner", null);
        same(byOwner, MaterialStorage.getMS(Material.PLAYER_HEAD, 0, 11, "-1", null), "owner wildcard matches");
        byOwner.setSpecialValue("new-owner");
        check(byOwner != MaterialStorage.getMS(Material.PLAYER_HEAD, 0, 11, "old-owner", null),
                "a warmed lookup must not keep matching the previous owner");
        same(byOwner, MaterialStorage.getMS(Material.PLAYER_HEAD, 0, 11, "new-owner", null), "new owner matches");

        MaterialStorage byTexture = MaterialStorage.getMS(Material.PLAYER_HEAD, 0, 12, "owner", "old-texture");
        same(byTexture, MaterialStorage.getMS(Material.PLAYER_HEAD, 0, 12, "alias", "old-texture"),
                "a matching texture takes precedence over the owner");
        byTexture.setSpecialValue2("new-texture");
        check(byTexture != MaterialStorage.getMS(Material.PLAYER_HEAD, 0, 12, "alias", "old-texture"),
                "an already cached alias must not keep matching the previous texture");
        same(byTexture, MaterialStorage.getMS(Material.PLAYER_HEAD, 0, 12, "alias", "new-texture"),
                "new texture matches under the same alias");
    }
}
