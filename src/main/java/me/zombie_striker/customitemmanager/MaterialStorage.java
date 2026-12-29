package me.zombie_striker.customitemmanager;

import me.zombie_striker.qg.items.ItemState;
import me.zombie_striker.qg.utils.CustomModelData;
import me.zombie_striker.qg.utils.ErrorReporter;
import com.cryptomorin.xseries.profiles.PlayerProfiles;
import com.cryptomorin.xseries.profiles.builder.XSkull;
import com.cryptomorin.xseries.profiles.gameprofile.MojangGameProfile;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.handlers.MultiVersionLookup;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public class MaterialStorage {

	private static final MaterialStorage EMPTY = new MaterialStorage(null, 0, 0);

	/** Every storage by material, oldest first: when several match a lookup, the oldest one is used. */
	private static final Map<Material, List<MaterialStorage>> STORE = new HashMap<>();
	/** The result of each lookup made so far, keyed by the looked up values. New storages never change it. */
	private static final Map<MaterialStorage, MaterialStorage> LOOKUPS = new ConcurrentHashMap<>();

	private int d;
	private Material m;
	private int variant = 0;
	private String specialValues = null;
	private String specialValues2 = null;

	private MaterialStorage(Material m, int d) {
		this.m = m;
		this.d = d;
	}

	private MaterialStorage(Material m, int d, int var) {
		this(m, d, var, null);
	}

	private MaterialStorage(Material m, int d, int var, String extraData) {
		this(m, d, var, extraData, null);
	}

	private MaterialStorage(Material m, int d, int var, String extraData, String ed2) {
		this.m = m;
		this.d = d;
		this.variant = var;
		this.specialValues = extraData;
		this.specialValues2 = ed2;
	}

	public static MaterialStorage getMS(Material m, int d, int var) {
		return getMS(m, d, var, null);
	}

	public static MaterialStorage getMS(Material m, int d, int var, String extraValue) {
		return getMS(m, d, var, extraValue, null);
	}

	public static MaterialStorage getMS(Material m, int d, int var, String extraValue, String ev2) {
		MaterialStorage key = new MaterialStorage(m, d, var, extraValue, ev2);
		MaterialStorage known = LOOKUPS.get(key);
		return known != null ? known : findOrStore(key);
	}

	private static MaterialStorage findOrStore(MaterialStorage key) {
		synchronized (STORE) {
			List<MaterialStorage> sameMaterial = STORE.computeIfAbsent(key.m, material -> new ArrayList<>());
			MaterialStorage result = null;
			for (MaterialStorage k : sameMaterial) {
				if (matchesMaterials(k, key.m, key.d) && matchVariants(k, key.variant) && matchHeads(k, key.specialValues, key.specialValues2)) {
					result = k;
					break;
				}
			}
			if (result == null) {
				result = key;
				sameMaterial.add(key);
			}
			LOOKUPS.put(key, result);
			return result;
		}
	}

	private static boolean matchesMaterials(MaterialStorage k, Material m, int d) {
		return (k.m == m && (k.d == d || k.d == -1));
	}

	public static boolean matchVariants(MaterialStorage k, int var) {
		return (!k.hasVariant() && var == 0) || (k.variant == var);
	}

	public static boolean matchHeads(MaterialStorage k, String ex1, String ex2) {
		boolean exb1 = (!k.hasSpecialValue() || k.hasSpecialValue2()
				|| (ex1 != null && (ex1.equals("-1") || k.getSpecialValue().equals(ex1))));
		boolean exb2 = (!k.hasSpecialValue2()
				|| (ex2 != null && (ex2.equals("-1") || k.getSpecialValue2().equals(ex2))));
		return exb1 && exb2;
	}

	public static MaterialStorage getMS(ItemStack is) {
		return getMS(is, getVariant(is));
	}

	@SuppressWarnings("UnstableApiUsage")
	public static MaterialStorage getMS(ItemStack is, int variant) {

		if (is == null) {
			return EMPTY;
		}

		ItemMeta itemMeta = is.getItemMeta();
		String owner = is.getType() == MultiVersionLookup.getSkull() ? ((SkullMeta) itemMeta).getOwner() : null;
		String texture = null;
		if (owner != null) {
			MojangGameProfile profile = XSkull.of(is).getProfile();
			if (profile != null)
				texture = PlayerProfiles.getTextureValue(profile);
		}
		int data = CustomModelData.SUPPORTED && itemMeta != null
				? (itemMeta.hasCustomModelData() ? itemMeta.getCustomModelData() : 0)
				: is.getDurability();
		return getMS(is.getType(), data, variant, owner, texture);
	}

	public static int getVariant(ItemStack is) {
		Integer tagged = ItemState.getVariant(is);
		if (tagged != null) return tagged;
		if (is != null && is.hasItemMeta()) {
			ItemMeta im = is.getItemMeta();

			if (im.hasLore()) {
				for (String lore : im.getLore()) {
					if (lore.startsWith(QAMain.getMessages().lore.variant)) {
						try {
							int id = Integer.parseInt(lore.split(QAMain.getMessages().lore.variant)[1].trim());
							return id;
						} catch (RuntimeException e4) {
							ErrorReporter.report("reading the variant from an item's lore", e4);
							return 0;
						}
					} else if (lore.startsWith(QAMain.getMessages().lore.variantLegacy)) {
						try {
							int id = Integer.parseInt(lore.split(QAMain.getMessages().lore.variantLegacy)[1].trim());
							return id;
						} catch (RuntimeException e4) {
							ErrorReporter.report("reading the variant from an item's lore", e4);
							return 0;
						}
					}
				}
			}
		}
		return 0;
	}

	public int getData() {
		return d;
	}

	public boolean hasSpecialValue() {
		return specialValues != null;
	}

	public String getSpecialValue() {
		return specialValues;
	}

	/** @deprecated Storages are shared and used as map keys. Pass the value to {@link #getMS} instead. */
	@Deprecated
	public void setSpecialValue(String s) {
		synchronized (STORE) {
			this.specialValues = s;
			LOOKUPS.clear();
		}
	}

	public boolean hasSpecialValue2() {
		return specialValues2 != null;
	}

	public String getSpecialValue2() {
		return specialValues2;
	}

	/** @deprecated Storages are shared and used as map keys. Pass the value to {@link #getMS} instead. */
	@Deprecated
	public void setSpecialValue2(String s) {
		synchronized (STORE) {
			this.specialValues2 = s;
			LOOKUPS.clear();
		}
	}

	public Material getMat() {
		return m;
	}

	public boolean hasVariant() {
		return variant > 0;
	}

	public int getVariant() {
		return variant;
	}

	@Override
	public String toString() {
		return "MaterialStorage{" +
				"d=" + d +
				", m=" + m +
				", variant=" + variant +
				", specialValues='" + specialValues + '\'' +
				", specialValues2='" + specialValues2 + '\'' +
				'}';
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		MaterialStorage that = (MaterialStorage) o;
		return d == that.d && variant == that.variant && m == that.m && Objects.equals(specialValues, that.specialValues) && Objects.equals(specialValues2, that.specialValues2);
	}

	@Override
	public int hashCode() {
		// Called for every item lookup, so without the array of Objects.hash
		int result = d;
		result = 31 * result + (m == null ? 0 : m.hashCode());
		result = 31 * result + variant;
		result = 31 * result + (specialValues == null ? 0 : specialValues.hashCode());
		return 31 * result + (specialValues2 == null ? 0 : specialValues2.hashCode());
	}
}
